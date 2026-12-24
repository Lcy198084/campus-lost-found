package com.lostfound.backend.service;

import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.dto.MessageDtos.ConversationView;
import com.lostfound.backend.dto.MessageDtos.MessagePage;
import com.lostfound.backend.dto.MessageDtos.MessageView;
import com.lostfound.backend.entity.Conversation;
import com.lostfound.backend.entity.Message;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.ConversationRepository;
import com.lostfound.backend.repository.MessageRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class MessageService {

    public static final int MAX_CONTENT_CHARS = 2000;
    private static final int PAGE_SIZE = 50;
    private static final int LATEST_SIZE = 100;
    private static final int RATE_LIMIT_PER_MINUTE = 20;
    private static final String RATE_LIMIT_KEY_PREFIX = "lostfound:chat:rate:";

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final SysUserRepository userRepository;
    private final StringRedisTemplate redisTemplate;

    public MessageService(ConversationRepository conversationRepository, MessageRepository messageRepository,
                          SysUserRepository userRepository, StringRedisTemplate redisTemplate) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public ConversationView open(Long targetUserId) {
        Long me = UserContext.require().id();
        if (targetUserId == null) {
            throw BusinessException.badRequest("请选择要私信的用户");
        }
        if (targetUserId.equals(me)) {
            throw BusinessException.badRequest("不能给自己发私信");
        }
        SysUser target = userRepository.findById(targetUserId)
                .orElseThrow(() -> BusinessException.notFound("用户不存在"));
        Long a = Math.min(me, targetUserId);
        Long b = Math.max(me, targetUserId);
        Conversation conversation = conversationRepository.findByUserAIdAndUserBId(a, b).orElseGet(() -> {
            Conversation created = new Conversation();
            created.setUserAId(a);
            created.setUserBId(b);
            created.setUpdatedAt(LocalDateTime.now());
            return conversationRepository.save(created);
        });
        return toView(conversation, me, displayName(target));
    }

    public List<ConversationView> list() {
        Long me = UserContext.require().id();
        List<Conversation> conversations = conversationRepository.findMine(me);
        if (conversations.isEmpty()) {
            return List.of();
        }
        List<Long> partnerIds = conversations.stream()
                .map(c -> partnerId(c, me))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> names = userRepository.findAllById(partnerIds).stream()
                .collect(Collectors.toMap(SysUser::getId, this::displayName));
        return conversations.stream()
                .map(c -> toView(c, me, names.getOrDefault(partnerId(c, me), "未知用户")))
                .toList();
    }

    public long unreadCount() {
        return messageRepository.countUnread(UserContext.require().id());
    }

    @Transactional
    public MessagePage messages(Long conversationId, Long afterId, Long beforeId) {
        Long me = UserContext.require().id();
        Conversation conversation = requireParticipant(conversationId, me);
        List<Message> rows;
        if (afterId != null) {
            rows = messageRepository.findByConversationIdAndIdGreaterThanOrderByIdAsc(
                    conversation.getId(), afterId, PageRequest.of(0, PAGE_SIZE));
            return new MessagePage(rows.stream().map(MessageService::toView).toList(), false);
        }
        if (beforeId != null) {
            rows = new ArrayList<>(messageRepository.findByConversationIdAndIdLessThanOrderByIdDesc(
                    conversation.getId(), beforeId, PageRequest.of(0, PAGE_SIZE)));
            boolean hasMore = rows.size() == PAGE_SIZE;
            Collections.reverse(rows);
            return new MessagePage(rows.stream().map(MessageService::toView).toList(), hasMore);
        }
        rows = new ArrayList<>(messageRepository.findByConversationIdOrderByIdDesc(
                conversation.getId(), PageRequest.of(0, LATEST_SIZE + 1)));
        boolean hasMore = rows.size() > LATEST_SIZE;
        if (hasMore) {
            rows = new ArrayList<>(rows.subList(0, LATEST_SIZE));
        }
        Collections.reverse(rows);
        return new MessagePage(rows.stream().map(MessageService::toView).toList(), hasMore);
    }

    @Transactional
    public MessageView send(Long conversationId, String rawContent) {
        Long me = UserContext.require().id();
        Conversation conversation = requireParticipant(conversationId, me);
        String content = rawContent == null ? "" : rawContent.strip();
        if (content.isEmpty()) {
            throw BusinessException.badRequest("消息内容不能为空");
        }
        if (content.codePointCount(0, content.length()) > MAX_CONTENT_CHARS) {
            throw BusinessException.badRequest("消息不能超过 " + MAX_CONTENT_CHARS + " 字");
        }
        checkRateLimit(me);
        Message message = new Message();
        message.setConversationId(conversation.getId());
        message.setSenderId(me);
        message.setContent(content);
        message.setIsRead(false);
        Message saved = messageRepository.save(message);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);
        return toView(saved);
    }

    @Transactional
    public void markRead(Long conversationId) {
        Long me = UserContext.require().id();
        Conversation conversation = requireParticipant(conversationId, me);
        messageRepository.markRead(conversation.getId(), me);
    }

    private Conversation requireParticipant(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> BusinessException.notFound("会话不存在"));
        if (!conversation.getUserAId().equals(userId) && !conversation.getUserBId().equals(userId)) {
            throw BusinessException.forbidden("无权访问该会话");
        }
        return conversation;
    }

    /**
     * 简单限流：每个用户每分钟最多发送 20 条消息，防止恶意刷屏。
     */
    private void checkRateLimit(Long userId) {
        String key = RATE_LIMIT_KEY_PREFIX + userId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofMinutes(1));
        }
        if (count != null && count > RATE_LIMIT_PER_MINUTE) {
            throw BusinessException.badRequest("发送太频繁，请稍后再试");
        }
    }

    private ConversationView toView(Conversation conversation, Long me, String targetName) {
        Message last = messageRepository.findFirstByConversationIdOrderByIdDesc(conversation.getId()).orElse(null);
        long unread = messageRepository.countByConversationIdAndSenderIdNotAndIsReadFalse(conversation.getId(), me);
        return new ConversationView(
                conversation.getId(),
                partnerId(conversation, me),
                targetName,
                last == null ? null : last.getContent(),
                last == null ? null : last.getCreatedAt(),
                unread,
                conversation.getCreatedAt(),
                conversation.getUpdatedAt());
    }

    private static Long partnerId(Conversation conversation, Long me) {
        return conversation.getUserAId().equals(me) ? conversation.getUserBId() : conversation.getUserAId();
    }

    private String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private static MessageView toView(Message message) {
        return new MessageView(
                message.getId(),
                message.getConversationId(),
                message.getSenderId(),
                message.getContent(),
                Boolean.TRUE.equals(message.getIsRead()),
                message.getCreatedAt());
    }
}
