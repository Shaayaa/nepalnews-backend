package com.nepalnews.event;

import lombok.*;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RawArticleEvent {
    private String title;
    private String url;
    private String description;
    private String author;
    private Instant publishedDate;
    private String sourceName;
    private String sourceCategory;
    private String sourceLanguage;
    private String publisherSlug;
    private String thumbnailUrl;
}

