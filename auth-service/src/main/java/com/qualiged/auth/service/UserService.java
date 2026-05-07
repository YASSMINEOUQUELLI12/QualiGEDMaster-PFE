package com.qualiged.auth.service;

import com.qualiged.auth.client.UserServiceClient;
import com.qualiged.auth.dto.AuthResponse;
import com.qualiged.auth.dto.LoginRequest;
import com.qualiged.auth.dto.RegisterRequest;
import com.qualiged.auth.dto.UserSyncDto;
import com.qualiged.auth.dto.kafka.EmailEvent;
import com.qualiged.auth.dto.kafka.NotificationEvent;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.repository.UserRepository;
import com.qualiged.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserServiceClient userServiceClient;
    private final KafkaProducerService kafkaProducerService;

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
        user.setActive(false);
        user.setPendingApproval(true);

        User savedUser = userRepository.save(user);

        // Notify admin about new registration
        notifyAdminNewRegistration(savedUser);

        return AuthResponse.builder()
                .token(null)
                .type("Bearer")
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .role(savedUser.getRole().toString())
                .message("Registration successful - awaiting admin approval")
                .build();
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

        log.info("User found: id={}, email={}, active={}, role={}", 
                user.getId(), user.getEmail(), user.isActive(), user.getRole());
        log.info("Stored password hash: {}", user.getPassword());

        if (user.isPendingApproval()) {
            log.error("User account is pending approval");
            throw new RuntimeException("Your account is pending admin approval. Please wait for confirmation email.");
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
                authUser.setUsername(userDto.getUsername());
                authUser.setPhone(userDto.getPhone());
                authUser.setDepartment(userDto.getDepartment());
                authUser.setJobTitle(userDto.getJobTitle());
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

    /**
     * Notify admin about new user registration via Kafka.
     */
    private void notifyAdminNewRegistration(User user) {
        try {
            // Get admin email - in production, fetch from database
            String adminEmail = "admin@qualiged.com";

            String emailBody = String.format(
                "<html><body>" +
                "<h2>Nouvelle demande d'inscription</h2>" +
                "<p>Un nouvel utilisateur s'est inscrit sur QualiGEDMaster et attend votre approbation.</p>" +
                "<h3>Détails de l'utilisateur :</h3>" +
                "<ul>" +
                "<li><strong>Nom :</strong> %s %s</li>" +
                "<li><strong>Email :</strong> %s</li>" +
                "<li><strong>Nom d'utilisateur :</strong> %s</li>" +
                "<li><strong>Téléphone :</strong> %s</li>" +
                "<li><strong>Département :</strong> %s</li>" +
                "<li><strong>Poste :</strong> %s</li>" +
                "</ul>" +
                "<p>Connectez-vous à l'interface d'administration pour approuver ou refuser cette demande.</p>" +
                "<br><p>Cordialement,<br>Le système QualiGEDMaster</p>" +
                "</body></html>",
                user.getFirstName(), user.getLastName(), user.getEmail(),
                user.getUsername(), user.getPhone(), user.getDepartment(), user.getJobTitle()
            );

            EmailEvent emailEvent = EmailEvent.builder()
                    .to(adminEmail)
                    .subject("Nouvelle inscription en attente d'approbation - QualiGEDMaster")
                    .body(emailBody)
                    .html(true)
                    .build();

            NotificationEvent notificationEvent = NotificationEvent.builder()
                    .userId(1L) // Admin user ID
                    .title("Nouvelle inscription en attente")
                    .message(String.format("%s %s (%s) attend votre approbation", 
                            user.getFirstName(), user.getLastName(), user.getEmail()))
                    .type("USER_REGISTRATION_PENDING")
                    .relatedUserId(user.getId())
                    .build();

            kafkaProducerService.sendEmailAndNotification(emailEvent, notificationEvent, "USER_REGISTRATION");
            log.info("Admin notified via Kafka about new registration: {}", user.getEmail());
        } catch (Exception e) {
            log.error("Failed to send Kafka notification for new registration: {}", e.getMessage());
        }
    }

    /**
     * Sync user to user-service after registration.
     */
    private void syncUserToUserService(User user) {
        try {
            log.info("Syncing user to user-service: {}", user.getEmail());
            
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
            
            // Call user-service to create user
            userServiceClient.createUser(userDto);
            log.info("User synced successfully to user-service: {}", user.getEmail());
            
        } catch (Exception e) {
            log.error("Error syncing user to user-service: {}", e.getMessage());
            // Don't throw exception here - user is already saved in auth-service
        }
    }
}
