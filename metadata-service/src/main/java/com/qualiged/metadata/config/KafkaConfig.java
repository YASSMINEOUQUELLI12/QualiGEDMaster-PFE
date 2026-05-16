package com.qualiged.metadata.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String METADATA_CREATED_TOPIC = "metadata-created";
    public static final String METADATA_UPDATED_TOPIC = "metadata-updated";
    public static final String METADATA_DELETED_TOPIC = "metadata-deleted";
    public static final String CONTENT_TYPE_CREATED_TOPIC = "content-type-created";
    public static final String FORM_GENERATED_TOPIC = "form-generated";
    public static final String MODEL_UPDATED_TOPIC = "MODEL_UPDATED";

    @Bean
    public NewTopic metadataCreatedTopic() {
        return TopicBuilder.name(METADATA_CREATED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic metadataUpdatedTopic() {
        return TopicBuilder.name(METADATA_UPDATED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic metadataDeletedTopic() {
        return TopicBuilder.name(METADATA_DELETED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic contentTypeCreatedTopic() {
        return TopicBuilder.name(CONTENT_TYPE_CREATED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic modelUpdatedTopic() {
        return TopicBuilder.name(MODEL_UPDATED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic formGeneratedTopic() {
        return TopicBuilder.name(FORM_GENERATED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
