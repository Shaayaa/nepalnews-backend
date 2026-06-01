package com.nepalnews.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic rawArticlesTopic() {
        return TopicBuilder.name("nepali-news-raw")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic processedArticlesTopic() {
        return TopicBuilder.name("nepali-news-processed")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
