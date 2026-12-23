package com.lostfound.backend.service;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Pages;
import com.lostfound.backend.dto.ClaimDtos.ClaimView;
import com.lostfound.backend.dto.ClaimDtos.CreateRequest;
import com.lostfound.backend.entity.Claim;
import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.ClaimRepository;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final LostItemRepository lostItemRepository;
    private final SeekPostRepository seekPostRepository;
    private final SysUserRepository userRepository;
    private final NotificationService notificationService;
    private final AiClient aiClient;
    private final LostItemService lostItemService;

    public ClaimService(ClaimRepository claimRepository, LostItemRepository lostItemRepository,
                        SeekPostRepository seekPostRepository, SysUserRepository userRepository,
                        NotificationService notificationService, AiClient aiClient,
                        LostItemService lostItemService) {
        this.claimRepository = claimRepository;
        this.lostItemRepository = lostItemRepository;
        this.seekPostRepository = seekPostRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.aiClient = aiClient;
        this.lostItemService = lostItemService;
    }

    @Transactional
    public ClaimView create(CreateRequest request) {
        LoginUser user = UserContext.require();
        LostItem item = lostItemRepository.findById(request.lostItemId())
                .orElseThrow(() -> BusinessException.notFound("失物不存在"));
        if (item.getPublisherId().equals(user.id())) {
            throw BusinessException.badRequest("不能认领自己发布的失物");
        }
        if (!Set.of("OPEN", "CLAIMING").contains(item.getStatus())) {
            throw BusinessException.badRequest("该失物当前状态不可认领");
        }
        if (request.seekPostId() != null) {
            SeekPost post = seekPostRepository.findById(request.seekPostId())
                    .orElseThrow(() -> BusinessException.badRequest("关联的寻物帖不存在"));
            if (!post.getUserId().equals(user.id())) {
                throw BusinessException.badRequest("关联的寻物帖不属于当前用户");
            }
        }
        boolean duplicated = claimRepository.findByLostItemIdAndStatus(item.getId(), "PENDING").stream()
                .anyMatch(claim -> claim.getApplicantId().equals(user.id()));
        if (duplicated) {
            throw BusinessException.badRequest("您已提交过认领申请，请等待处理");
        }

        Claim claim = new Claim();
        claim.setLostItemId(item.getId());
        claim.setSeekPostId(request.seekPostId());
        claim.setApplicantId(user.id());
        claim.setProof(request.proof().trim());
        claim.setStatus("PENDING");
        Claim saved = claimRepository.save(claim);

        if (!"CLAIMING".equals(item.getStatus())) {
            item.setStatus("CLAIMING");
            lostItemRepository.save(item);
        }

        String applicantName = displayName(user.id());
        notificationService.create(item.getPublisherId(), "CLAIM", "收到新的认领申请",
                "用户 " + applicantName + " 申请认领《" + item.getTitle() + "》，请及时审核", saved.getId());
        return toViews(List.of(saved)).get(0);
    }

    public PageResult<ClaimView> mine(int page, int size) {
        Long userId = UserContext.require().id();
        Page<Claim> result = claimRepository.findByApplicantIdOrderByCreatedAtDesc(userId,
                Pages.of(page, size, Sort.unsorted()));
        return PageResult.of(result, toViews(result.getContent()));
    }

    public PageResult<ClaimView> received(int page, int size) {
        Long userId = UserContext.require().id();
        Page<Claim> result = claimRepository.findReceivedByPublisher(userId, Pages.of(page, size, Sort.unsorted()));
        return PageResult.of(result, toViews(result.getContent()));
    }

    /**
     * 管理员查看全部认领申请，可按状态筛选。
     */
    public PageResult<ClaimView> adminList(String status, int page, int size) {
        UserContext.requireAdmin();
        Pageable pageable = Pages.ofLatest(page, size);
        Page<Claim> result = StringUtils.hasText(status)
                ? claimRepository.findByStatus(status.trim().toUpperCase(), pageable)
                : claimRepository.findAll(pageable);
        return PageResult.of(result, toViews(result.getContent()));
    }

    @Transactional
    public ClaimView handle(Long id, String status) {
        String target = status == null ? "" : status.trim().toUpperCase();
        if (!Set.of("APPROVED", "REJECTED").contains(target)) {
            throw BusinessException.badRequest("审核状态不合法");
        }
        Claim claim = claimRepository.findById(id).orElseThrow(() -> BusinessException.notFound("认领申请不存在"));
        if (!"PENDING".equals(claim.getStatus())) {
            throw BusinessException.badRequest("该申请已处理");
        }
        LostItem item = lostItemRepository.findById(claim.getLostItemId())
                .orElseThrow(() -> BusinessException.notFound("失物不存在"));
        LoginUser user = UserContext.require();
        if (!user.isAdmin() && !item.getPublisherId().equals(user.id())) {
            throw BusinessException.forbidden("无权处理该认领申请");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = claimRepository.updateStatusIfPending(claim.getId(), target, now);
        if (updated == 0) {
            throw BusinessException.badRequest("该申请已处理");
        }
        claim.setStatus(target);
        claim.setHandledAt(now);
        Claim saved = claim;

        if ("APPROVED".equals(target)) {
            item.setStatus("CLAIMED");
            lostItemRepository.save(item);
            aiClient.upsertItems(java.util.List.of(lostItemService.toIndexPayload(item)));

            for (Claim other : claimRepository.findByLostItemIdAndStatus(item.getId(), "PENDING")) {
                if (other.getId().equals(saved.getId())) {
                    continue;
                }
                other.setStatus("REJECTED");
                other.setHandledAt(now);
                claimRepository.save(other);
                notificationService.create(other.getApplicantId(), "CLAIM", "认领申请未通过",
                        "您对《" + item.getTitle() + "》的认领申请未通过，该失物已确认归属其他用户", other.getId());
            }

            if (claim.getSeekPostId() != null) {
                seekPostRepository.findById(claim.getSeekPostId()).ifPresent(post -> {
                    if ("SEARCHING".equals(post.getStatus())) {
                        post.setStatus("FOUND");
                        seekPostRepository.save(post);
                    }
                });
            }
            notificationService.create(claim.getApplicantId(), "CLAIM", "认领申请已通过",
                    "您对《" + item.getTitle() + "》的认领申请已通过，请与发布者在站内私信约定领取方式", saved.getId());
            notificationService.create(item.getPublisherId(), "CLAIM", "收到的认领申请已通过",
                    "您发布的《" + item.getTitle() + "》认领申请已通过，请与申请人在站内私信约定领取方式", saved.getId());
        } else {
            boolean hasOtherPending = claimRepository.findByLostItemIdAndStatus(item.getId(), "PENDING").stream()
                    .anyMatch(other -> !other.getId().equals(saved.getId()));
            if (!hasOtherPending && "CLAIMING".equals(item.getStatus())) {
                item.setStatus("OPEN");
                lostItemRepository.save(item);
            }
            notificationService.create(claim.getApplicantId(), "CLAIM", "认领申请未通过",
                    "您对《" + item.getTitle() + "》的认领申请未通过", saved.getId());
        }
        return toViews(List.of(saved)).get(0);
    }

    private List<ClaimView> toViews(List<Claim> claims) {
        if (claims.isEmpty()) {
            return List.of();
        }
        Set<Long> itemIds = claims.stream().map(Claim::getLostItemId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> itemTitles = lostItemRepository.findAllById(itemIds).stream()
                .collect(Collectors.toMap(LostItem::getId, LostItem::getTitle));
        Set<Long> userIds = claims.stream().map(Claim::getApplicantId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername()));
        return claims.stream().map(claim -> new ClaimView(
                claim.getId(),
                claim.getLostItemId(),
                itemTitles.getOrDefault(claim.getLostItemId(), "失物已删除"),
                claim.getSeekPostId(),
                claim.getApplicantId(),
                userNames.get(claim.getApplicantId()),
                claim.getProof(),
                claim.getStatus(),
                claim.getCreatedAt(),
                claim.getHandledAt())).toList();
    }

    private String displayName(Long userId) {
        return userRepository.findById(userId)
                .map(u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername())
                .orElse("用户" + userId);
    }
}
