package com.lostfound.backend.repository;

import com.lostfound.backend.entity.Message;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Optional<Message> findFirstByConversationIdOrderByIdDesc(Long conversationId);

    List<Message> findByConversationIdOrderByIdDesc(Long conversationId, Pageable pageable);

    List<Message> findByConversationIdAndIdGreaterThanOrderByIdAsc(Long conversationId, Long afterId, Pageable pageable);

    List<Message> findByConversationIdAndIdLessThanOrderByIdDesc(Long conversationId, Long beforeId, Pageable pageable);

    long countByConversationIdAndSenderIdNotAndIsReadFalse(Long conversationId, Long senderId);

    @Modifying
    @Query("update Message m set m.isRead = true where m.conversationId = :convId and m.senderId <> :uid and m.isRead = false")
    int markRead(@Param("convId") Long convId, @Param("uid") Long uid);

    @Query("select count(m) from Message m, Conversation c where m.conversationId = c.id "
            + "and (c.userAId = :uid or c.userBId = :uid) and m.senderId <> :uid and m.isRead = false")
    long countUnread(@Param("uid") Long uid);
}
