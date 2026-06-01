package com.nepalnews.repository;

import com.nepalnews.entity.Publisher;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PublisherRepository extends JpaRepository<Publisher, UUID> {

    // Find by slug (used in Kafka consumer to look up publisher)
    Optional<Publisher> findBySlug(String slug);

    // Find by name
    Optional<Publisher> findByName(String name);

    // Get all active publishers (for the publisher filter on frontend)
    List<Publisher> findByIsActiveTrueOrderByNameAsc();
}