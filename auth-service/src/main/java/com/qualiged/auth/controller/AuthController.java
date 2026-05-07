package com.qualiged.auth.controller;

import com.qualiged.auth.dto.AuthResponse;
import com.qualiged.auth.dto.LoginRequest;
import com.qualiged.auth.dto.RegisterRequest;
import com.qualiged.auth.dto.UserSyncDto;
import com.qualiged.auth.entity.User;
import com.qualiged.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            AuthResponse response = userService.login(request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            AuthResponse response = userService.register(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Auth service is running");
    }

    @PostMapping("/sync-user")
    public ResponseEntity<?> syncUser(@RequestBody UserSyncDto userDto) {
        try {
            log.info("Syncing user from user-service: {}", userDto.getEmail());
            userService.syncUser(userDto);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Failed to sync user: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    record ErrorResponse(String message) {}
}
