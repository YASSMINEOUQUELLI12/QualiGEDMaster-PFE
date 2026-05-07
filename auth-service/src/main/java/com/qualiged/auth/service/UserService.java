package com.qualiged.auth.service;

import com.qualiged.auth.dto.AuthResponse;
import com.qualiged.auth.dto.LoginRequest;
import com.qualiged.auth.dto.RegisterRequest;
import com.qualiged.auth.dto.UserSyncDto;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.repository.UserRepository;
import com.qualiged.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;

@Slf4j

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RestTemplate restTemplate;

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
        user.setActive(true);

        User savedUser = userRepository.save(user);

        String token = jwtUtil.generateToken(savedUser.getEmail(), savedUser.getId(), savedUser.getEmail(), savedUser.getRole().toString());

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .message("Registration successful")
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
            log.info("Fetching user from user-service: {}", email);
            
            // Call user-service to get user details
            String userServiceUrl = "http://localhost:8082/users/email/" + email;
            UserSyncDto userDto = restTemplate.getForObject(userServiceUrl, UserSyncDto.class);
            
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
