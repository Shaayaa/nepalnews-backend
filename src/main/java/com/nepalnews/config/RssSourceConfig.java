package com.nepalnews.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "rss")
@PropertySource(value = "classpath:rss-sources.yml", factory = YamlPropertySourceFactory.class)
@Data
public class RssSourceConfig {
    private List<RssSource> sources;

    @Data
    public static class RssSource {
        private String name;
        private String url;
        private String category;
        private String language;
        private String publisher;
    }
}