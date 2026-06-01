package com.nepalnews.consumer;

import com.nepalnews.entity.*;
import com.nepalnews.event.RawArticleEvent;
import com.nepalnews.repository.*;
import com.nepalnews.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.ZonedDateTime;

@Component @Slf4j @RequiredArgsConstructor
public class ArticleConsumer {

    private final ArticleRepository articleRepository;
    private final PublisherRepository publisherRepository;
    private final CategoryRepository categoryRepository;
    private final DeduplicationService deduplication;
    private final AiSummaryService aiSummary;

    @KafkaListener(topics = "nepali-news-raw", groupId = "nepalnews-group")
    @Transactional
    public void processArticle(RawArticleEvent event) {
        if (event.getTitle() == null || event.getUrl() == null) return;

        // 1. Deduplication check
        if (deduplication.isDuplicate(event.getUrl(), event.getTitle())) {
            log.debug("Duplicate article skipped: {}", event.getUrl());
            return;
        }

        // 2. Look up publisher and category
        Publisher publisher = publisherRepository
                .findBySlug(event.getPublisherSlug()).orElse(null);
        Category category = categoryRepository
                .findBySlug(event.getSourceCategory()).orElse(null);

        // 3. Generate AI summary
        String summary = aiSummary.generateSummary(
                event.getTitle(), event.getDescription(), event.getSourceLanguage());

        // 4. Build and save article
        String hash = deduplication.computeHash(event.getUrl(), event.getTitle());
        Article article = Article.builder()
                .title(event.getTitle())
                .aiSummary(summary)
                .originalExcerpt(truncate(event.getDescription(), 500))
                .sourceName(event.getSourceName())
                .sourceUrl(event.getUrl())
                .thumbnailUrl(event.getThumbnailUrl())
                .author(event.getAuthor())
                .publisher(publisher)
                .category(category)
                .language(event.getSourceLanguage())
                .articleHash(hash)
                .isProcessed(true)
                .publishedAt(event.getPublishedDate() != null
                        ? event.getPublishedDate().atZone(java.time.ZoneOffset.UTC) : ZonedDateTime.now())
                .build();

        articleRepository.save(article);
        log.info("Saved article: {}", article.getTitle());
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return null;
        String plain = text.replaceAll("<[^>]+>", ""); // strip HTML tags
        return plain.length() > maxLength ? plain.substring(0, maxLength) + "..." : plain;
    }
}
