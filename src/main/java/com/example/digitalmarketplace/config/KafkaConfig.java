package com.example.digitalmarketplace.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.*;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableScheduling
public class KafkaConfig {
    @Bean
    DefaultErrorHandler kafkaErrors(KafkaTemplate<String, String> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template);
        recoverer.setFailIfSendResultIsError(true);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000, 3));
    }

    @Bean
    NewTopic failedPurchases() {
        return TopicBuilder.name("product-purchased.DLT").partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic failedGrants() {
        return TopicBuilder.name("access-granted.DLT").partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic purchasedTopic() {
        return TopicBuilder.name("product-purchased").partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic grantedTopic() {
        return TopicBuilder.name("access-granted").partitions(1).replicas(1).build();
    }
}
