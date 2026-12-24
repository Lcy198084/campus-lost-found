package com.lostfound.backend.repository;

import com.lostfound.backend.entity.MatchRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MatchRecordRepository extends JpaRepository<MatchRecord, Long> {

    List<MatchRecord> findBySeekPostIdOrderByScoreDesc(Long seekPostId);

    Optional<MatchRecord> findBySeekPostIdAndLostItemId(Long seekPostId, Long lostItemId);

    List<MatchRecord> findByLostItemId(Long lostItemId);

    void deleteBySeekPostId(Long seekPostId);

    @Query("select count(m) from MatchRecord m where m.score >= 60")
    long countHighScore();

    @Query("select coalesce(avg(m.score), 0) from MatchRecord m")
    double averageScore();

    long countByFeedback(String feedback);
}
