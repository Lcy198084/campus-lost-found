package com.lostfound.backend.repository;

import com.lostfound.backend.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderBySortAscIdAsc();
}
