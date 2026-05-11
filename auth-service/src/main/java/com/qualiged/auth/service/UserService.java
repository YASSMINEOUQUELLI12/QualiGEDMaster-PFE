package com.qualiged.auth.service;

import com.qualiged.auth.client.NotificationServiceClient;
import com.qualiged.auth.client.UserServiceClient;
import com.qualiged.auth.dto.AuthResponse;
import com.qualiged.auth.dto.LoginRequest;
import com.qualiged.auth.dto.NotificationRequest;
import com.qualiged.auth.dto.RegisterRequest;
import com.qualiged.auth.dto.UserSyncDto;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.enums.Role;
import com.qualiged.auth.repository.UserRepository;
import com.qualiged.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserServiceClient userServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setUsername(request.getUsername());
        user.setPhone(request.getPhone());
        user.setDepartment(request.getDepartment());
        user.setJobTitle(request.getJobTitle());
        // User must be approved by admin before they can login
        user.setActive(false);
        user.setPendingApproval(true);

        User savedUser = userRepository.save(user);

        // Notify all admins about the new registration
        notifyAdminsAboutNewRegistration(savedUser);

        // Don't generate token on registration - user must wait for admin approval
        return AuthResponse.builder()
                .type("Bearer")
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .message("Registration successful. Please wait for admin approval before logging in.")
                .build();
    }

    /**
     * Notifies all admins when a new user registers and is waiting for approval.
     */
    private void notifyAdminsAboutNewRegistration(User newUser) {
        try {
            // Find all admin users
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            log.info("Found {} admin(s) to notify about new registration", admins.size());

            for (User admin : admins) {
                try {
                    NotificationRequest notificationRequest = new NotificationRequest();
                    notificationRequest.setUserId(admin.getId());
                    notificationRequest.setTitle("Nouvelle inscription en attente");
                    notificationRequest.setMessage(String.format(
                            "L'utilisateur %s %s (%s) s'est inscrit et attend votre approbation.",
                            newUser.getFirstName(),
                            newUser.getLastName(),
                            newUser.getEmail()
                    ));
                    notificationRequest.setType("REGISTRATION_APPROVAL");
                    notificationRequest.setRelatedUserId(newUser.getId());

                    notificationServiceClient.createNotification(notificationRequest);
                    log.info("Notification sent to admin: {} ({})", admin.getEmail(), admin.getId());
                } catch (Exception e) {
                    log.error("Failed to send notification to admin {}: {}", admin.getEmail(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Error notifying admins about new registration: {}", e.getMessage());
            // Don't fail the registration if notification fails
        }
    }

    public AuthResponse login(LoginRequest request) {
        log.info("=== LOGIN ATTEMPT ===");
        log.info("Email: {}", request.getEmail());
        log.info("Password length: {}", request.getPassword().length());
        
        // Use local database to find user by email
        log.info("Looking for user in local database: {}", request.getEmail());
        User user = userRepository.findByEmail(request.getEmail()).orElse(null);
        
        // If user not found locally, try to sync from user-service
        if (user == null) {
            log.warn("User not found in auth-service database: {}. Attempting to sync from user-service...", request.getEmail());
            user = syncUserFromUserService(request.getEmail(), request.getPassword());
            if (user == null) {
                log.error("User not found in user-service either: {}", request.getEmail());
                throw new RuntimeException("Invalid email or password");
            }
            log.info("User synced successfully from user-service: {}", request.getEmail());
        }

        log.info("User found: id={}, email={}, active={}, pendingApproval={}, role={}", 
                user.getId(), user.getEmail(), user.isActive(), user.isPendingApproval(), user.getRole());

        // Check if user is pending approval (newly registered, not yet approved by admin)
        if (user.isPendingApproval()) {
            log.error("User account is pending admin approval");
            throw new RuntimeException("Your account is pending approval. Please wait for admin to approve your registration.");
        }

        if (!user.isActive()) {
            log.error("User account is deactivated");
            throw new RuntimeException("Account is deactivated");
        }

        log.info("Attempting password match...");
        log.info("Input password: {}", request.getPassword());
        log.info("Stored hash: {}", user.getPassword());
        
        boolean passwordMatches;
        try {
            passwordMatches = passwordEncoder.matches(request.getPassword(), user.getPassword());
            log.info("Password match result: {}", passwordMatches);
        } catch (Exception e) {
            log.error("Error during password matching: {}", e.getMessage(), e);
            throw new RuntimeException("Invalid email or password");
        }
        
        if (!passwordMatches) {
            log.error("Password does not match. Input: {}, Stored hash: {}", 
                request.getPassword(), user.getPassword());
            throw new RuntimeException("Invalid email or password");
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail(), user.getId(), user.getEmail(), user.getRole().toString());

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().toString())
                .message("Login successful")
                .build();
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public void syncUser(UserSyncDto userDto) {
        try {
            log.info("Syncing user: {}", userDto.getEmail());
            // Check if user already exists
            if (!userRepository.existsByEmail(userDto.getEmail())) {
                // Create new user in auth-service database
                User authUser = new User();
                authUser.setEmail(userDto.getEmail());
                authUser.setPassword(userDto.getPassword());
                authUser.setFirstName(userDto.getFirstName());
                authUser.setLastName(userDto.getLastName());
                authUser.setRole(userDto.getRole());
                authUser.setActive(userDto.getActive() != null ? userDto.getActive() : true);
                authUser.setCreatedAt(java.time.LocalDateTime.now());
                
                userRepository.save(authUser);
                log.info("User synced successfully: {}", userDto.getEmail());
            } else {
                log.info("User already exists in auth-service: {}", userDto.getEmail());
            }
        } catch (Exception e) {
            log.error("Error syncing user: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to sync user: " + e.getMessage());
        }
    }

    /**
     * Sync user from user-service during login if not found locally.
     * This allows users created in user-service to login without manual sync.
     */
    private User syncUserFromUserService(String email, String password) {
        try {
            log.info("Fetching user from user-service via Feign: {}", email);
            
            // Call user-service to get user details using Feign client
            UserSyncDto userDto = userServiceClient.getUserByEmail(email);
            
            if (userDto == null) {
                log.warn("User not found in user-service: {}", email);
                return null;
            }
            
            log.info("User found in user-service: {} {}, role={}", 
                    userDto.getFirstName(), userDto.getLastName(), userDto.getRole());
            
            // Verify password matches before syncing
            if (!passwordEncoder.matches(password, userDto.getPassword())) {
                log.error("Password mismatch for user: {}", email);
                return null;
            }
            
            // Sync user to auth-service database
            syncUser(userDto);
            
            // Return the newly synced user
            return userRepository.findByEmail(email).orElse(null);
            
        } catch (Exception e) {
            log.error("Error fetching user from user-service: {}", e.getMessage());
            return null;
        }
    }
}
