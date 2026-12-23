package com.lostfound.backend.repository;

import com.lostfound.backend.entity.Claim;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Page<Claim> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    @Query("select c from Claim c where c.lostItemId in "
            + "(select i.id from LostItem i where i.publisherId = :userId) order by c.createdAt desc")
    Page<Claim> findReceivedByPublisher(@Param("userId") Long userId, Pageable pageable);

    List<Claim> findByLostItemIdAndStatus(Long lostItemId, String status);

    List<Claim> findByLostItemId(Long lostItemId);

    long countByStatus(String status);

    Page<Claim> findByStatus(String status, Pageable pageable);

    /**
     * 仅当申请仍处于 PENDING 时才更新状态，返回受影响行数。并发审核时只有一个请求能成功。
     */
    @Modifying
    @Query("update Claim c set c.status = :status, c.handledAt = :handledAt where c.id = :id and c.status = 'PENDING'")
    int updateStatusIfPending(@Param("id") Long id, @Param("status") String status,
                              @Param("handledAt") LocalDateTime handledAt);
}
