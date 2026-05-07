package com.qualiged.auth.service;

import com.qualiged.auth.dto.kafka.EmailEvent;
import com.qualiged.auth.dto.kafka.EmailNotificationEvent;
import com.qualiged.auth.dto.kafka.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProducerService {

    private final KafkaTemplate<String, EmailNotificationEvent> kafkaTemplate;

    @Value("${kafka.topic.notifications:notifications}")
    private String notificationTopic;

    public void sendEmailAndNotification(EmailEvent email, NotificationEvent notification, String eventType) {
        EmailNotificationEvent event = EmailNotificationEvent.builder()
                .email(email)
                .notification(notification)
                .eventType(eventType)
                .build();

        CompletableFuture<SendResult<String, EmailNotificationEvent>> future =
                kafkaTemplate.send(notificationTopic, eventType, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Message sent successfully to topic {} with offset: {}",
                        notificationTopic, result.getRecordMetadata().offset());
            } else {
                log.error("Failed to send message to topic {}: {}", notificationTopic, ex.getMessage());
            }
        });
    }

    public void sendEmailOnly(EmailEvent email, String eventType) {
        sendEmailAndNotification(email, null, eventType);
    }

    public void sendNotificationOnly(NotificationEvent notification, String eventType) {
        sendEmailAndNotification(null, notification, eventType);
    }
}
