package com.nepalnews.service;

import com.nepalnews.config.RssSourceConfig;
import com.nepalnews.event.RawArticleEvent;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.net.URL;
import java.util.List;

@Service @Slf4j @RequiredArgsConstructor
public class FeedFetcherService {

    private final RssSourceConfig sourceConfig;
    private final KafkaTemplate<String, RawArticleEvent> kafkaTemplate;
    private static final String TOPIC = "nepali-news-raw";

    @Scheduled(fixedRateString = "${news.fetch.interval}")
    public void fetchAllFeeds() {
        log.info("Starting feed fetch for {} sources", sourceConfig.getSources().size());
        sourceConfig.getSources().parallelStream().forEach(this::fetchFeed);
    }

    private void fetchFeed(RssSourceConfig.RssSource source) {
        try {
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new XmlReader(new URL(source.getUrl())));
            List<SyndEntry> entries = feed.getEntries();
            log.info("Fetched {} articles from {}", entries.size(), source.getName());

            for (SyndEntry entry : entries) {
                RawArticleEvent event = RawArticleEvent.builder()
                        .title(entry.getTitle())
                        .url(entry.getLink())
                        .description(entry.getDescription() != null
                                ? entry.getDescription().getValue() : "")
                        .author(entry.getAuthor())
                        .publishedDate(entry.getPublishedDate() != null
                                ? entry.getPublishedDate().toInstant() : null)
                        .sourceName(source.getName())
                        .sourceCategory(source.getCategory())
                        .sourceLanguage(source.getLanguage())
                        .publisherSlug(source.getPublisher())
                        .build();
                kafkaTemplate.send(TOPIC, event.getUrl(), event);
            }
        } catch (Exception e) {
            log.error("Failed to fetch feed from {}: {}", source.getUrl(), e.getMessage());
        }
    }
}
