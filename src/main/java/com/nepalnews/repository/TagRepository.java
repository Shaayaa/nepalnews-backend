package com.nepalnews.repository;

import com.nepalnews.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface TagRepository extends JpaRepository<Tag, UUID> {

    Optional<Tag> findBySlug(String slug);
    Optional<Tag> findByName(String name);
}