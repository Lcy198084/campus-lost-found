package com.lostfound.backend.repository;

import com.lostfound.backend.entity.SeekPost;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface SeekPostRepository extends JpaRepository<SeekPost, Long>, JpaSpecificationExecutor<SeekPost> {

    List<SeekPost> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    long countByStatus(String status);

    @Query(value = "select date_format(created_at, '%m-%d') as d, count(*) from seek_post "
            + "where created_at >= date_sub(curdate(), interval 6 day) "
            + "group by date_format(created_at, '%m-%d') order by d", nativeQuery = true)
    List<Object[]> dailyTrend();
}
