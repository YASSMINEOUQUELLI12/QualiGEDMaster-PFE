package com.qualiged.notification.service;

import com.qualiged.notification.dto.CreateNotificationRequest;
import com.qualiged.notification.dto.SendEmailRequest;
import com.qualiged.notification.entity.Notification;
import com.qualiged.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Transactional
    public Notification createNotification(CreateNotificationRequest request) {
        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .title(request.getTitle())
                .message(request.getMessage())
                .type(request.getType())
                .relatedUserId(request.getRelatedUserId())
                .read(false)
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("Notification created for user: {}, type: {}", request.getUserId(), request.getType());
        return saved;
    }

    @Transactional
    public void sendEmailAndNotification(SendEmailRequest emailRequest, CreateNotificationRequest notificationRequest) {
        // Send email
        if (emailRequest.isHtml()) {
            emailService.sendHtmlEmail(emailRequest.getTo(), emailRequest.getSubject(), emailRequest.getBody());
        } else {
            emailService.sendSimpleEmail(emailRequest.getTo(), emailRequest.getSubject(), emailRequest.getBody());
        }

        // Create in-app notification only if notificationRequest is not null
        if (notificationRequest != null) {
            createNotification(notificationRequest);
        }
    }

    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getUnreadNotifications(Long userId) {
        return notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        notification.setRead(true);
        notification.setReadAt(java.time.LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId);
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(java.time.LocalDateTime.now());
        }
        notificationRepository.saveAll(unread);
    }
}
