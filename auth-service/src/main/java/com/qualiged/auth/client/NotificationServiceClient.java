package com.qualiged.auth.client;

import com.qualiged.auth.dto.NotificationRequest;
import com.qualiged.auth.dto.SendEmailRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "notification-service", url = "http://localhost:8085")
public interface NotificationServiceClient {

    @PostMapping("/api/notifications")
    ResponseEntity<Map<String, Object>> createNotification(@RequestBody NotificationRequest request);

    @PostMapping("/api/notifications/send-email-and-notify")
    ResponseEntity<Map<String, String>> sendEmailAndNotify(@RequestBody EmailAndNotificationRequest request);

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    class EmailAndNotificationRequest {
        private SendEmailRequest emailRequest;
        private NotificationRequest notificationRequest;
    }
}
