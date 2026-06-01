package com.nepalnews.service;

import com.nepalnews.entity.Article;
import com.nepalnews.entity.Tag;
import com.nepalnews.repository.ArticleRepository;
import com.nepalnews.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.ZonedDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ArticleProcessingService {

    private final ArticleRepository articleRepository;
    private final TagRepository     tagRepository;
    private final OllamaService     ollamaService;

    private static final int BATCH_SIZE = 5;  // articles per batch

    /**
     * Runs every 2 minutes.
     * Picks up unprocessed articles and generates AI summaries + tags.
     * initialDelay = 30s: gives Ollama time to warm up after Spring starts.
     */
    @Scheduled(fixedDelay = 120_000, initialDelay = 30_000)
    public void processUnprocessedArticles() {

        // Check Ollama is available before wasting time querying the DB
        if (!ollamaService.isAvailable()) {
            log.warn("Ollama not available — skipping AI processing cycle. " +
                    "Make sure 'ollama serve' is running.");
            return;
        }

        // Fetch one batch of unprocessed articles
        List<Article> unprocessed = articleRepository
                .findUnprocessed(PageRequest.of(0, BATCH_SIZE));

        if (unprocessed.isEmpty()) {
            log.debug("No unprocessed articles — AI queue is empty");
            return;
        }

        log.info("AI Processing — starting batch of {} articles", unprocessed.size());
        int successCount = 0;
        int failCount    = 0;

        for (Article article : unprocessed) {
            boolean ok = processSingleArticle(article);
            if (ok) successCount++; else failCount++;

            // Small pause between articles to avoid hammering Ollama
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        }

        log.info("AI Processing batch done — {} succeeded, {} failed",
                successCount, failCount);
    }

    @Transactional
    protected boolean processSingleArticle(Article article) {
        try {
            log.debug("Processing: {}", article.getTitle());

            // ── Step 1: Generate AI summary ────────────────────────
            // Use the excerpt if available, otherwise use the title
            String inputText = article.getOriginalExcerpt() != null
                    ? article.getOriginalExcerpt()
                    : article.getTitle();

            String summary = ollamaService.generateSummary(
                    article.getTitle(),
                    inputText,
                    article.getLanguage()
            );

            // ── Step 2: Use summary or fall back to excerpt ─────────
            if (summary != null && !summary.isBlank()) {
                article.setAiSummary(summary);
                log.debug("Summary generated ({} chars): {}",
                        summary.length(), summary.substring(0, Math.min(80, summary.length())));
            } else {
                // Fallback: use the excerpt as the summary so article still displays
                article.setAiSummary(
                        article.getOriginalExcerpt() != null
                                ? article.getOriginalExcerpt()
                                : article.getTitle()
                );
                log.debug("Using excerpt as fallback summary for: {}", article.getTitle());
            }

            // ── Step 3: Generate and save tags ──────────────────────
            List<String> tagNames = ollamaService.generateTags(
                    article.getTitle(), article.getAiSummary());

            for (String tagName : tagNames) {
                // Find existing tag or create new one
                Tag tag = tagRepository.findByName(tagName)
                        .orElseGet(() -> tagRepository.save(
                                Tag.builder()
                                        .name(tagName)
                                        .slug(tagName.replaceAll("[^a-z0-9]", "-"))
                                        .build()
                        ));
                article.getTags().add(tag);
            }

            // ── Step 4: Mark as processed ───────────────────────────
            article.setIsProcessed(true);
            article.setProcessedAt(ZonedDateTime.now(ZoneOffset.UTC));

            // ── Step 5: Save everything ─────────────────────────────
            articleRepository.save(article);
            return true;

        } catch (Exception e) {
            log.error("Failed to process article '{}': {}",
                    article.getTitle(), e.getMessage());
            // Don't mark as processed — it will be retried next cycle
            return false;
        }
    }
}