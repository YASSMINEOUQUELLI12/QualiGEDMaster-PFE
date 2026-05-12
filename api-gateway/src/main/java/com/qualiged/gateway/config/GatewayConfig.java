package com.qualiged.gateway.config;

import com.qualiged.gateway.filter.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@org.springframework.boot.context.properties.EnableConfigurationProperties(GatewayUriProperties.class)
public class GatewayConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final GatewayUriProperties gatewayUri;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Auth Service Admin - Protected routes FIRST (more specific)
                .route("auth-service-admin", r -> r
                        .path("/api/auth/admin/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getAuth()))

                // Auth Service - Public routes (no JWT filter, no rewrite needed)
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        // stripPrefix(1) removes "api" → /auth/login (avoid rewritePath "${...}" being treated as a Spring placeholder)
                        .filters(f -> f.stripPrefix(1))
                        .uri(gatewayUri.getAuth()))

                // User Service - Protected routes (with JWT filter)
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getUser()))

                // Document Service - Protected routes (with JWT filter)
                .route("document-service", r -> r
                        .path("/api/documents/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getDocument()))

                // Conversion Service - Protected (server-to-server or UI with JWT)
                .route("conversion-service", r -> r
                        .path("/api/conversions/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getConversion()))

                // Workflow Service - Protected
                .route("workflow-service", r -> r
                        .path("/api/workflows/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getWorkflow()))

                // Notification Service - Protected
                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(gatewayUri.getNotification()))

                .build();
    }
}
