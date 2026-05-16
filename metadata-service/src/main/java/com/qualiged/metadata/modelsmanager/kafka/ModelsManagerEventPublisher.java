package com.qualiged.metadata.modelsmanager.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ModelsManagerEventPublisher {

    public static final String MODEL_UPDATED_TOPIC = "MODEL_UPDATED";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishModelUpdated(Long modelId, String modelCode, String action) {
        try {
            String payload = "{\"modelId\":" + modelId +
                    ",\"modelCode\":\"" + modelCode.replace("\"", "\\\"") + "\"" +
                    ",\"action\":\"" + action + "\"}";
            kafkaTemplate.send(MODEL_UPDATED_TOPIC, String.valueOf(modelId), payload);
        } catch (Exception e) {
            log.warn("Kafka MODEL_UPDATED publish failed: {}", e.getMessage());
        }
    }
}
