package com.nepalnews.repository;

import com.nepalnews.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    // Find by slug (used in Kafka consumer and API filtering)
    Optional<Category> findBySlug(String slug);

    // All active categories in display order (for the category bar)
    List<Category> findByIsActiveTrueOrderByDisplayOrderAsc();
}