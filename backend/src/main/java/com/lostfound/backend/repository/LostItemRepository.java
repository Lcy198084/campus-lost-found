package com.lostfound.backend.repository;

import com.lostfound.backend.entity.LostItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface LostItemRepository extends JpaRepository<LostItem, Long>, JpaSpecificationExecutor<LostItem> {

    long countByStatus(String status);

    @Query("select i.categoryId, count(i) from LostItem i group by i.categoryId")
    List<Object[]> countByCategory();

    @Query(value = "select date_format(created_at, '%m-%d') as d, count(*) from lost_item "
            + "where created_at >= date_sub(curdate(), interval 6 day) "
            + "group by date_format(created_at, '%m-%d') order by d", nativeQuery = true)
    List<Object[]> dailyTrend();
}
