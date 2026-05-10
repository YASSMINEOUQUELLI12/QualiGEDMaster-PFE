package com.qualiged.auth.controller;

import com.qualiged.auth.client.UserServiceClient;
import com.qualiged.auth.dto.UserSyncDto;
import com.qualiged.auth.dto.kafka.EmailEvent;
import com.qualiged.auth.dto.kafka.NotificationEvent;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.enums.Role;
import com.qualiged.auth.repository.UserRepository;
import com.qualiged.auth.service.KafkaProducerService;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/auth/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminController {

    private final UserRepository userRepository;
    private final KafkaProducerService kafkaProducerService;
    private final UserServiceClient userServiceClient;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/pending-users")
    public ResponseEntity<List<PendingUserResponse>> getPendingUsers() {
        // Role validation enforced by @PreAuthorize annotation
        List<User> pendingUsers = userRepository.findByActiveFalseAndPendingApprovalTrue();
        List<PendingUserResponse> response = pendingUsers.stream()
                .map(user -> PendingUserResponse.builder()
                        .id(user.getId())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .email(user.getEmail())
                        .username(user.getUsername())
                        .phone(user.getPhone())
                        .department(user.getDepartment())
                        .jobTitle(user.getJobTitle())
                        .createdAt(user.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/approve-user/{userId}")
    public ResponseEntity<Map<String, String>> approveUser(
            @PathVariable Long userId,
            @RequestBody ApproveUserRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.isPendingApproval()) {
            throw new RuntimeException("User is not pending approval");
        }

        // Update user status
        user.setActive(true);
        user.setPendingApproval(false);
        user.setRole(request.getRole());
        userRepository.save(user);

        // Sync to user-service
        syncUserToUserService(user);

        // Send notification to user
        notifyUserApproved(user);

        Map<String, String> response = new HashMap<>();
        response.put("message", "User approved successfully");
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/reject-user/{userId}")
    public ResponseEntity<Map<String, String>> rejectUser(
            @PathVariable Long userId,
            @RequestBody(required = false) RejectUserRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.isPendingApproval()) {
            throw new RuntimeException("User is not pending approval");
        }

        String reason = request != null && request.getReason() != null ? request.getReason()
                : "Votre demande d'inscription a été refusée.";

        // Notify user before deleting
        notifyUserRejected(user, reason);

        // Delete user from auth-service
        userRepository.delete(user);

        Map<String, String> response = new HashMap<>();
        response.put("message", "User rejected and removed");
        return ResponseEntity.ok(response);
    }

    private void syncUserToUserService(User user) {
        try {
            UserSyncDto userDto = new UserSyncDto();
            userDto.setEmail(user.getEmail());
            userDto.setPassword(user.getPassword());
            userDto.setFirstName(user.getFirstName());
            userDto.setLastName(user.getLastName());
            userDto.setUsername(user.getUsername());
            userDto.setPhone(user.getPhone());
            userDto.setDepartment(user.getDepartment());
            userDto.setJobTitle(user.getJobTitle());
            userDto.setRole(user.getRole());
            userDto.setActive(user.isActive());

            userServiceClient.createUser(userDto);
            log.info("Approved user synced to user-service: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Error syncing approved user to user-service: {}", e.getMessage());
        }
    }

    private void notifyUserApproved(User user) {
        try {
            String emailBody = String.format(
                "<html><body>" +
                "<h2>Votre compte a été approuvé !</h2>" +
                "<p>Bonjour %s %s,</p>" +
                "<p>Votre demande d'inscription sur QualiGEDMaster a été approuvée.</p>" +
                "<p><strong>Rôle attribué :</strong> %s</p>" +
                "<p>Vous pouvez maintenant vous connecter avec vos identifiants.</p>" +
                "<br><p>Cordialement,<br>L'équipe QualiGEDMaster</p>" +
                "</body></html>",
                user.getFirstName(), user.getLastName(), user.getRole()
            );

            EmailEvent emailEvent = EmailEvent.builder()
                    .to(user.getEmail())
                    .subject("Votre compte QualiGEDMaster a été approuvé")
                    .body(emailBody)
                    .html(true)
                    .build();

            kafkaProducerService.sendEmailOnly(emailEvent, "USER_APPROVED");
            log.info("Approval notification sent via Kafka to user: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send approval notification via Kafka: {}", e.getMessage());
        }
    }

    private void notifyUserRejected(User user, String reason) {
        try {
            String emailBody = String.format(
                "<html><body>" +
                "<h2>Votre demande d'inscription a été refusée</h2>" +
                "<p>Bonjour %s %s,</p>" +
                "<p>Nous sommes désolés de vous informer que votre demande d'inscription sur QualiGEDMaster a été refusée.</p>" +
                "<p><strong>Motif :</strong> %s</p>" +
                "<p>Si vous avez des questions, veuillez contacter l'administrateur.</p>" +
                "<br><p>Cordialement,<br>L'équipe QualiGEDMaster</p>" +
                "</body></html>",
                user.getFirstName(), user.getLastName(), reason
            );

            EmailEvent emailEvent = EmailEvent.builder()
                    .to(user.getEmail())
                    .subject("Votre demande d'inscription QualiGEDMaster")
                    .body(emailBody)
                    .html(true)
                    .build();

            kafkaProducerService.sendEmailOnly(emailEvent, "USER_REJECTED");
            log.info("Rejection notification sent via Kafka to user: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send rejection notification via Kafka: {}", e.getMessage());
        }
    }

    @Data
    @Builder
    public static class PendingUserResponse {
        private Long id;
        private String firstName;
        private String lastName;
        private String email;
        private String username;
        private String phone;
        private String department;
        private String jobTitle;
        private java.time.LocalDateTime createdAt;
    }

    @Data
    public static class ApproveUserRequest {
        private Role role;
    }

    @Data
    public static class RejectUserRequest {
        private String reason;
    }
}
