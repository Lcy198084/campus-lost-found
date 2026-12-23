package com.lostfound.backend.repository;

import com.lostfound.backend.entity.MatchRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchRecordRepository extends JpaRepository<MatchRecord, Long> {

    List<MatchRecord> findBySeekPostIdOrderByScoreDesc(Long seekPostId);

    Optional<MatchRecord> findBySeekPostIdAndLostItemId(Long seekPostId, Long lostItemId);

    List<MatchRecord> findByLostItemId(Long lostItemId);

    void deleteBySeekPostId(Long seekPostId);
}
