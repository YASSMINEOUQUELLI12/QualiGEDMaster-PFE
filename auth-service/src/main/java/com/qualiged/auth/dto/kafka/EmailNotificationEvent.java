package com.qualiged.auth.dto.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailNotificationEvent implements Serializable {
    private EmailEvent email;
    private NotificationEvent notification;
    private String eventType; // USER_REGISTRATION, USER_APPROVED, USER_REJECTED
}
