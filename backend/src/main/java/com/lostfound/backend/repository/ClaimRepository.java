package com.lostfound.backend.repository;

import com.lostfound.backend.entity.Claim;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Page<Claim> findByApplicantIdOrderByCreatedAtDesc(Long applicantId, Pageable pageable);

    @Query("select c from Claim c where c.lostItemId in "
            + "(select i.id from LostItem i where i.publisherId = :userId) order by c.createdAt desc")
    Page<Claim> findReceivedByPublisher(@Param("userId") Long userId, Pageable pageable);

    List<Claim> findByLostItemIdAndStatus(Long lostItemId, String status);

    List<Claim> findByLostItemId(Long lostItemId);
}
