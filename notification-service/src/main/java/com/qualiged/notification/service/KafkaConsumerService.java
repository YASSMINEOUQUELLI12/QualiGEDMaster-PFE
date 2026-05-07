package com.qualiged.notification.service;

import com.qualiged.notification.dto.CreateNotificationRequest;
import com.qualiged.notification.dto.SendEmailRequest;
import com.qualiged.notification.dto.kafka.EmailEvent;
import com.qualiged.notification.dto.kafka.EmailNotificationEvent;
import com.qualiged.notification.dto.kafka.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final NotificationService notificationService;
    private final EmailService emailService;

    @KafkaListener(
            topics = "${kafka.topic.notifications:notifications}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void listenEmailNotificationEvents(
            @Payload EmailNotificationEvent event,
            Acknowledgment acknowledgment) {

        log.info("Received Kafka event: {}, type: {}", event.getEventType(), event.getEventType());

        try {
            // Send email if present
            if (event.getEmail() != null) {
                sendEmail(event.getEmail());
            }

            // Create in-app notification if present
            if (event.getNotification() != null) {
                createNotification(event.getNotification());
            }

            // Acknowledge the message
            acknowledgment.acknowledge();
            log.info("Successfully processed event: {}", event.getEventType());

        } catch (Exception e) {
            log.error("Error processing event: {}. Error: {}", event.getEventType(), e.getMessage(), e);
            // Don't acknowledge - message will be retried
            throw e;
        }
    }

    private void sendEmail(EmailEvent emailEvent) {
        try {
            if (emailEvent.isHtml()) {
                emailService.sendHtmlEmail(
                        emailEvent.getTo(),
                        emailEvent.getSubject(),
                        emailEvent.getBody()
                );
            } else {
                emailService.sendSimpleEmail(
                        emailEvent.getTo(),
                        emailEvent.getSubject(),
                        emailEvent.getBody()
                );
            }
            log.info("Email sent to: {}", emailEvent.getTo());
        } catch (Exception e) {
            log.error("Failed to send email to: {}. Error: {}", emailEvent.getTo(), e.getMessage());
            throw e;
        }
    }

    private void createNotification(NotificationEvent notificationEvent) {
        try {
            CreateNotificationRequest request = CreateNotificationRequest.builder()
                    .userId(notificationEvent.getUserId())
                    .title(notificationEvent.getTitle())
                    .message(notificationEvent.getMessage())
                    .type(notificationEvent.getType())
                    .relatedUserId(notificationEvent.getRelatedUserId())
                    .build();

            notificationService.createNotification(request);
            log.info("Notification created for user: {}", notificationEvent.getUserId());
        } catch (Exception e) {
            log.error("Failed to create notification for user: {}. Error: {}",
                    notificationEvent.getUserId(), e.getMessage());
            throw e;
        }
    }
}
