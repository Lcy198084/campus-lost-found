package com.lostfound.backend.repository;

import com.lostfound.backend.entity.SeekPost;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SeekPostRepository extends JpaRepository<SeekPost, Long>, JpaSpecificationExecutor<SeekPost> {

    List<SeekPost> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    long countByStatus(String status);
}
