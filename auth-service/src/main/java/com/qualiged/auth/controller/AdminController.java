package com.qualiged.auth.controller;

import com.qualiged.auth.dto.PendingUserDto;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.repository.UserRepository;
import com.qualiged.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminController {

    private final UserRepository userRepository;
    private final UserService userService;

    @GetMapping("/admin/pending-users")
    public ResponseEntity<List<PendingUserDto>> getPendingUsers() {
        log.info("Fetching pending users...");
        List<User> pendingUsers = userRepository.findByActiveFalseAndPendingApprovalTrue();
        List<PendingUserDto> response = pendingUsers.stream()
                .map(this::toPendingUserDto)
                .collect(Collectors.toList());
        log.info("Found {} pending users", response.size());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/admin/approve-user/{userId}")
    public ResponseEntity<Map<String, String>> approveUser(
            @PathVariable Long userId,
            @RequestBody Map<String, String> request) {
        log.info("Approving user: {}", userId);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        String roleStr = request.getOrDefault("role", "USER");
        user.setActive(true);
        user.setPendingApproval(false);
        try {
            user.setRole(com.qualiged.auth.enums.Role.valueOf(roleStr));
        } catch (IllegalArgumentException e) {
            user.setRole(com.qualiged.auth.enums.Role.USER);
        }
        
        userRepository.save(user);
        log.info("User {} approved successfully", userId);
        
        return ResponseEntity.ok(Map.of("message", "User approved successfully"));
    }

    @PostMapping("/admin/reject-user/{userId}")
    public ResponseEntity<Map<String, String>> rejectUser(
            @PathVariable Long userId,
            @RequestBody(required = false) Map<String, String> request) {
        log.info("Rejecting user: {}", userId);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Delete the user or mark as rejected
        userRepository.delete(user);
        log.info("User {} rejected and deleted", userId);
        
        return ResponseEntity.ok(Map.of("message", "User rejected successfully"));
    }

    private PendingUserDto toPendingUserDto(User user) {
        return PendingUserDto.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .username(user.getUsername())
                .phone(user.getPhone())
                .department(user.getDepartment())
                .jobTitle(user.getJobTitle())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : null)
                .build();
    }
}
