package com.example.digitalmarketplace.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class KafkaConfig {
    @Bean
    NewTopic purchasedTopic() {
        return TopicBuilder.name("product-purchased").partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic grantedTopic() {
        return TopicBuilder.name("access-granted").partitions(1).replicas(1).build();
    }
}
