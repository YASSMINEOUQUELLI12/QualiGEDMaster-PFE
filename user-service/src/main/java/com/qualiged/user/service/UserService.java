package com.qualiged.user.service;

import com.qualiged.user.client.AuthServiceClient;
import com.qualiged.user.dto.UserSyncDto;
import com.qualiged.user.entity.User;
import com.qualiged.user.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private AuthServiceClient authServiceClient;

    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        if (user.getUsername() != null && userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        
        // Encode password with BCrypt
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        User savedUser = userRepository.save(user);
        
        // Synchronize with auth-service using Feign client
        try {
            log.info("Synchronizing user with auth-service: {}", savedUser.getEmail());
            UserSyncDto syncDto = new UserSyncDto(
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getEmail(),
                savedUser.getPassword(), // Already encoded
                savedUser.getRole(),
                savedUser.getActive() != null ? savedUser.getActive() : true
            );
            authServiceClient.syncUser(syncDto);
            log.info("User synchronized successfully with auth-service");
        } catch (Exception e) {
            log.error("Failed to synchronize user with auth-service: {}", e.getMessage());
            // Continue even if sync fails - user is still created in user-service
        }
        
        return savedUser;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User updateUser(Long id, User updatedUser) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (updatedUser.getFirstName() != null) {
            user.setFirstName(updatedUser.getFirstName());
        }
        if (updatedUser.getLastName() != null) {
            user.setLastName(updatedUser.getLastName());
        }
        if (updatedUser.getPhone() != null) {
            user.setPhone(updatedUser.getPhone());
        }
        if (updatedUser.getRole() != null) {
            user.setRole(updatedUser.getRole());
        }
        if (updatedUser.getDepartment() != null) {
            user.setDepartment(updatedUser.getDepartment());
        }
        if (updatedUser.getJobTitle() != null) {
            user.setJobTitle(updatedUser.getJobTitle());
        }
        if (updatedUser.getActive() != null) {
            user.setActive(updatedUser.getActive());
        }

        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("User not found");
        }
        userRepository.deleteById(id);
    }
}
