package com.lostfound.backend.service;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.MatchTaskPublisher;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Pages;
import com.lostfound.backend.common.SearchKeywords;
import com.lostfound.backend.dto.LostItemDtos.LostItemView;
import com.lostfound.backend.dto.LostItemDtos.SaveRequest;
import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.SysUserRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class LostItemService {

    public static final Set<String> STATUSES = Set.of("OPEN", "CLAIMING", "CLAIMED", "CLOSED");

    private final LostItemRepository lostItemRepository;
    private final SysUserRepository userRepository;
    private final MatchRecordRepository matchRecordRepository;
    private final CategoryService categoryService;
    private final AiClient aiClient;
    private final MatchTaskPublisher matchTaskPublisher;

    public LostItemService(LostItemRepository lostItemRepository, SysUserRepository userRepository,
                           MatchRecordRepository matchRecordRepository, CategoryService categoryService,
                           AiClient aiClient, MatchTaskPublisher matchTaskPublisher) {
        this.lostItemRepository = lostItemRepository;
        this.userRepository = userRepository;
        this.matchRecordRepository = matchRecordRepository;
        this.categoryService = categoryService;
        this.aiClient = aiClient;
        this.matchTaskPublisher = matchTaskPublisher;
    }

    @Transactional
    public LostItemView create(SaveRequest request) {
        categoryService.validateExists(request.categoryId());
        LostItem item = new LostItem();
        item.setPublisherId(UserContext.require().id());
        applyRequest(item, request);
        item.setStatus("OPEN");
        LostItem saved = lostItemRepository.save(item);
        syncIndexAndRematch(saved);
        return toView(saved);
    }

    public PageResult<LostItemView> list(String status, Long categoryId, String keyword, int page, int size) {
        return query(status, categoryId, keyword, null, page, size);
    }

    public PageResult<LostItemView> mine(int page, int size) {
        return query(null, null, null, UserContext.require().id(), page, size);
    }

    public LostItemView detail(Long id) {
        return toView(getOrThrow(id));
    }

    @Transactional
    public LostItemView update(Long id, SaveRequest request) {
        LostItem item = getOrThrow(id);
        checkOwner(item);
        categoryService.validateExists(request.categoryId());
        applyRequest(item, request);
        LostItem saved = lostItemRepository.save(item);
        syncIndexAndRematch(saved);
        return toView(saved);
    }

    @Transactional
    public LostItemView changeStatus(Long id, String status) {
        String target = status == null ? "" : status.trim().toUpperCase();
        if (!STATUSES.contains(target)) {
            throw BusinessException.badRequest("失物状态不合法");
        }
        LostItem item = getOrThrow(id);
        checkOwner(item);
        item.setStatus(target);
        LostItem saved = lostItemRepository.save(item);
        syncIndexAndRematch(saved);
        return toView(saved);
    }

    @Transactional
    public void delete(Long id) {
        LostItem item = getOrThrow(id);
        checkOwner(item);
        aiClient.deleteItem(id);
        matchRecordRepository.deleteAll(matchRecordRepository.findByLostItemId(id));
        lostItemRepository.delete(item);
    }

    public LostItem getOrThrow(Long id) {
        return lostItemRepository.findById(id).orElseThrow(() -> BusinessException.notFound("失物不存在"));
    }

    /**
     * 组装推送给 AI 服务的索引数据。
     */
    public Map<String, Object> toIndexPayload(LostItem item) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", item.getId());
        payload.put("title", item.getTitle());
        if (item.getCategoryId() != null) {
            payload.put("category_id", item.getCategoryId());
            String categoryName = categoryService.namesOf(List.of(item.getCategoryId())).get(item.getCategoryId());
            if (categoryName != null) {
                payload.put("category_name", categoryName);
            }
        }
        putIfPresent(payload, "color", item.getColor());
        putIfPresent(payload, "brand", item.getBrand());
        putIfPresent(payload, "location", item.getLocation());
        putIfPresent(payload, "description", item.getDescription());
        putIfPresent(payload, "status", item.getStatus());
        return payload;
    }

    /**
     * 按给定顺序返回失物视图，供语义搜索结果回查数据库使用。
     */
    public List<LostItemView> viewsInOrder(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<Long, LostItem> found = lostItemRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(LostItem::getId, item -> item));
        List<LostItem> ordered = ids.stream().map(found::get).filter(Objects::nonNull).toList();
        return toViews(ordered);
    }

    private void syncIndexAndRematch(LostItem item) {
        aiClient.upsertItems(List.of(toIndexPayload(item)));
        if ("OPEN".equals(item.getStatus())) {
            matchTaskPublisher.enqueueAllSearching();
        }
    }

    private PageResult<LostItemView> query(String status, Long categoryId, String keyword, Long publisherId,
                                           int page, int size) {
        Specification<LostItem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (publisherId != null) {
                predicates.add(cb.equal(root.get("publisherId"), publisherId));
            }
            if (StringUtils.hasText(keyword)) {
                List<Predicate> termPredicates = new ArrayList<>();
                for (List<List<String>> alternatives : SearchKeywords.parse(keyword)) {
                    List<Predicate> orParts = new ArrayList<>();
                    for (List<String> parts : alternatives) {
                        List<Predicate> andParts = new ArrayList<>();
                        for (String part : parts) {
                            String like = "%" + part + "%";
                            andParts.add(cb.or(
                                    cb.like(root.get("title"), like),
                                    cb.like(root.get("description"), like),
                                    cb.like(root.get("location"), like),
                                    cb.like(root.get("color"), like)));
                        }
                        orParts.add(cb.and(andParts.toArray(new Predicate[0])));
                    }
                    termPredicates.add(cb.or(orParts.toArray(new Predicate[0])));
                }
                if (!termPredicates.isEmpty()) {
                    predicates.add(cb.and(termPredicates.toArray(new Predicate[0])));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<LostItem> result = lostItemRepository.findAll(spec, Pages.ofLatest(page, size));
        return PageResult.of(result, toViews(result.getContent()));
    }

    private LostItemView toView(LostItem item) {
        LostItemView view = toViews(List.of(item)).get(0);
        return view;
    }

    private List<LostItemView> toViews(List<LostItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = items.stream().map(LostItem::getPublisherId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername()));
        Collection<Long> categoryIds = items.stream().map(LostItem::getCategoryId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> categoryNames = categoryService.namesOf(categoryIds);
        return items.stream().map(item -> new LostItemView(
                item.getId(),
                item.getPublisherId(),
                userNames.get(item.getPublisherId()),
                item.getTitle(),
                item.getCategoryId(),
                item.getCategoryId() == null ? null : categoryNames.get(item.getCategoryId()),
                item.getColor(),
                item.getBrand(),
                item.getLocation(),
                item.getFoundTime(),
                item.getDescription(),
                item.getImageUrl(),
                item.getStatus(),
                item.getCreatedAt(),
                item.getUpdatedAt())).toList();
    }

    private void checkOwner(LostItem item) {
        LoginUser user = UserContext.require();
        if (!user.isAdmin() && !item.getPublisherId().equals(user.id())) {
            throw BusinessException.forbidden("无权操作该失物");
        }
    }

    private static void applyRequest(LostItem item, SaveRequest request) {
        item.setTitle(request.title().trim());
        item.setCategoryId(request.categoryId());
        item.setColor(trimToNull(request.color()));
        item.setBrand(trimToNull(request.brand()));
        item.setLocation(trimToNull(request.location()));
        item.setFoundTime(request.foundTime());
        item.setDescription(trimToNull(request.description()));
        item.setImageUrl(trimToNull(request.imageUrl()));
    }

    private static void putIfPresent(Map<String, Object> map, String key, String value) {
        if (StringUtils.hasText(value)) {
            map.put(key, value);
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
