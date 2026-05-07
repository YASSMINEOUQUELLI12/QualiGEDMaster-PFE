package com.qualiged.user.config;

import com.qualiged.user.entity.User;
import com.qualiged.user.enums.Role;
import com.qualiged.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeUsers();
    }

    private void initializeUsers() {
        // Créer utilisateur ADMIN si n'existe pas
        if (!userRepository.existsByEmail("admin@qualiged.com")) {
            User admin = User.builder()
                    .firstName("Admin")
                    .lastName("QualiGED")
                    .email("admin@qualiged.com")
                    .password(passwordEncoder.encode("123456789"))
                    .role(Role.ADMIN)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();
            
            userRepository.save(admin);
            log.info("Admin user created in user-service: admin@qualiged.com");
        }

        // Créer utilisateur USER si n'existe pas
        if (!userRepository.existsByEmail("user@qualiged.com")) {
            User user = User.builder()
                    .firstName("User")
                    .lastName("QualiGED")
                    .email("user@qualiged.com")
                    .password(passwordEncoder.encode("123456"))
                    .role(Role.USER)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();
            
            userRepository.save(user);
            log.info("User created in user-service: user@qualiged.com");
        }

        // Créer utilisateur AUDITEUR si n'existe pas
        if (!userRepository.existsByEmail("auditeur@qualiged.com")) {
            User auditeur = User.builder()
                    .firstName("Auditeur")
                    .lastName("QualiGED")
                    .email("auditeur@qualiged.com")
                    .password(passwordEncoder.encode("123456"))
                    .role(Role.AUDITEUR)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();
            
            userRepository.save(auditeur);
            log.info("Auditeur created in user-service: auditeur@qualiged.com");
        }

        log.info("User-service database initialization completed");
    }
}
