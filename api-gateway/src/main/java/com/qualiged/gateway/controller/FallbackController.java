package com.qualiged.gateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
@Slf4j
public class FallbackController {

    @GetMapping("/auth")
    public ResponseEntity<Map<String, Object>> authFallback() {
        log.warn("Auth service fallback triggered");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(createFallbackResponse("Auth Service", "Authentication service is currently unavailable"));
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> userFallback() {
        log.warn("User service fallback triggered");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(createFallbackResponse("User Service", "User service is currently unavailable"));
    }

    @GetMapping("/documents")
    public ResponseEntity<Map<String, Object>> documentFallback() {
        log.warn("Document service fallback triggered");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(createFallbackResponse("Document Service", "Document service is currently unavailable"));
    }

    private Map<String, Object> createFallbackResponse(String service, String message) {
        return Map.of(
                "service", service,
                "status", "FALLBACK",
                "message", message,
                "timestamp", LocalDateTime.now().toString(),
                "suggestion", "Please try again later or contact support"
        );
    }
}
