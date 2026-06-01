package com.nepalnews.repository;

import com.nepalnews.entity.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ArticleRepository extends JpaRepository<Article, UUID> {

    // ── DEDUPLICATION ─────────────────────────────────────────
    // Called before every insert — must be extremely fast
    // Uses the indexed article_hash column
    boolean existsByArticleHash(String hash);

    // ── MAIN FEED ─────────────────────────────────────────────
    // Paginated latest articles (the home page feed)
    Page<Article> findByIsPublishedTrueOrderByPublishedAtDesc(
            Pageable pageable);

    // Latest articles filtered by language
    Page<Article> findByLanguageAndIsPublishedTrueOrderByPublishedAtDesc(
            String language, Pageable pageable);

    // ── CATEGORY FEED ─────────────────────────────────────────
    // Spring parses: findBy + Category + Slug → JOIN categories ON slug = ?
    Page<Article> findByCategorySlugAndIsPublishedTrue(
            String categorySlug, Pageable pageable);

    // ── PUBLISHER FEED ────────────────────────────────────────
    Page<Article> findByPublisherSlugAndIsPublishedTrue(
            String publisherSlug, Pageable pageable);

    // ── SEARCH ────────────────────────────────────────────────
    // Custom JPQL query — searches title AND summary
    @Query("SELECT a FROM Article a WHERE a.isPublished = true " +
            "AND (" +
            "  LOWER(a.title)     LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "  LOWER(a.aiSummary) LIKE LOWER(CONCAT('%', :q, '%'))" +
            ") ORDER BY a.publishedAt DESC")
    Page<Article> searchArticles(@Param("q") String query, Pageable pageable);

    // ── TRENDING ──────────────────────────────────────────────
    // Top articles by view count — used for the trending sidebar
    @Query("SELECT a FROM Article a WHERE a.isPublished = true " +
            "ORDER BY a.viewCount DESC")
    List<Article> findTopTrending(Pageable pageable);

    // ── AI PROCESSING QUEUE ───────────────────────────────────
    // Articles saved but not yet summarized by AI
    @Query("SELECT a FROM Article a WHERE a.isProcessed = false " +
            "ORDER BY a.fetchedAt ASC")
    List<Article> findUnprocessed(Pageable pageable);

    // ── VIEW COUNT ────────────────────────────────────────────
    // Atomic increment — more efficient than fetch+save
    @Modifying
    @Query("UPDATE Article a SET a.viewCount = a.viewCount + 1 WHERE a.id = :id")
    void incrementViewCount(@Param("id") UUID id);
}