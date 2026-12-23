package com.lostfound.backend.repository;

import com.lostfound.backend.entity.Conversation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findByUserAIdAndUserBId(Long userAId, Long userBId);

    @Query("select c from Conversation c where c.userAId = :uid or c.userBId = :uid order by c.updatedAt desc, c.id desc")
    List<Conversation> findMine(@Param("uid") Long uid);
}
