package com.lostfound.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.dto.MessageDtos.ConversationView;
import com.lostfound.backend.dto.MessageDtos.MessageView;
import com.lostfound.backend.entity.Conversation;
import com.lostfound.backend.entity.Message;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.ConversationRepository;
import com.lostfound.backend.repository.MessageRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class MessageServiceTest {

    private ConversationRepository conversationRepository;
    private MessageRepository messageRepository;
    private SysUserRepository userRepository;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private MessageService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        conversationRepository = mock(ConversationRepository.class);
        messageRepository = mock(MessageRepository.class);
        userRepository = mock(SysUserRepository.class);
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(any(String.class))).thenReturn(1L);
        service = new MessageService(conversationRepository, messageRepository, userRepository, redisTemplate);
        UserContext.set(new LoginUser(1L, "u1", "USER"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private Conversation conversation(long id, long a, long b) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setUserAId(a);
        conversation.setUserBId(b);
        conversation.setUpdatedAt(LocalDateTime.now());
        return conversation;
    }

    @Test
    void cannotOpenConversationWithSelf() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.open(1L));
        assertEquals(400, ex.getCode());
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void openIsIdempotentAndShowsTargetName() {
        SysUser target = new SysUser();
        target.setId(2L);
        target.setUsername("chen_yu");
        target.setNickname("陈屿");
        Conversation existing = conversation(9L, 1L, 2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(conversationRepository.findByUserAIdAndUserBId(1L, 2L)).thenReturn(Optional.of(existing));
        when(messageRepository.findFirstByConversationIdOrderByIdDesc(9L)).thenReturn(Optional.empty());
        when(messageRepository.countByConversationIdAndSenderIdNotAndIsReadFalse(9L, 1L)).thenReturn(0L);

        ConversationView view = service.open(2L);

        assertEquals(9L, view.id());
        assertEquals(2L, view.targetUserId());
        assertEquals("陈屿", view.targetName());
        assertNull(view.lastMessage());
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void openCreatesConversationWithSortedIds() {
        SysUser target = new SysUser();
        target.setId(5L);
        target.setUsername("target");
        UserContext.set(new LoginUser(8L, "u8", "USER"));
        when(userRepository.findById(5L)).thenReturn(Optional.of(target));
        when(conversationRepository.findByUserAIdAndUserBId(5L, 8L)).thenReturn(Optional.empty());
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(invocation -> {
            Conversation saved = invocation.getArgument(0);
            saved.setId(12L);
            return saved;
        });
        when(messageRepository.findFirstByConversationIdOrderByIdDesc(12L)).thenReturn(Optional.empty());
        when(messageRepository.countByConversationIdAndSenderIdNotAndIsReadFalse(12L, 8L)).thenReturn(0L);

        ConversationView view = service.open(5L);

        assertEquals(12L, view.id());
        assertEquals(5L, view.targetUserId());
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test
    void thirdPartyCannotReadMessages() {
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conversation(9L, 1L, 2L)));
        UserContext.set(new LoginUser(3L, "u3", "USER"));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.messages(9L, null, null));
        assertEquals(403, ex.getCode());
    }

    @Test
    void sendRejectsContentLongerThan2000Codepoints() {
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conversation(9L, 1L, 2L)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.send(9L, "字".repeat(2001)));
        assertEquals(400, ex.getCode());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void sendTrimsContentAndUpdatesConversation() {
        Conversation conv = conversation(9L, 1L, 2L);
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conv));
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> {
            Message saved = invocation.getArgument(0);
            saved.setId(77L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });

        MessageView view = service.send(9L, "  你好，请问耳机还在吗？  ");

        assertEquals(77L, view.id());
        assertEquals("你好，请问耳机还在吗？", view.content());
        assertEquals(1L, view.senderId());
        verify(conversationRepository).save(conv);
    }

    @Test
    void sendRejectsTooManyMessagesInOneMinute() {
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conversation(9L, 1L, 2L)));
        when(valueOperations.increment(anyString())).thenReturn(21L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.send(9L, "刷屏测试"));
        assertEquals(400, ex.getCode());
        verify(messageRepository, never()).save(any());
    }

    @Test
    void markReadAndUnreadCountDelegateToRepository() {
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conversation(9L, 1L, 2L)));
        when(messageRepository.countUnread(1L)).thenReturn(3L);

        service.markRead(9L);

        verify(messageRepository).markRead(9L, 1L);
        assertEquals(3L, service.unreadCount());
    }
}
