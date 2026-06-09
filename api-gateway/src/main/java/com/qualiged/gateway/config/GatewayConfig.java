package com.qualiged.gateway.config;

import com.qualiged.gateway.filter.AdminRoleGatewayFilter;
import com.qualiged.gateway.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private AdminRoleGatewayFilter adminRoleGatewayFilter;

    @Value("${gateway.uri.auth}")
    private String authUri;

    @Value("${gateway.uri.user}")
    private String userUri;

    @Value("${gateway.uri.document}")
    private String documentUri;

    @Value("${gateway.uri.workflow}")
    private String workflowUri;

    @Value("${gateway.uri.notification}")
    private String notificationUri;

    @Value("${gateway.uri.metadata}")
    private String metadataUri;

    @Value("${gateway.uri.storage}")
    private String storageUri;

    @Value("${gateway.uri.conversion}")
    private String conversionUri;

    @Value("${gateway.uri.ai-summary}")
    private String aiSummaryUri;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service-admin", r -> r
                        .path("/api/auth/admin/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(authUri))

                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(authUri))

                .route("user-service", r -> r
                        .path("/api/users/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(userUri))

                .route("document-service", r -> r
                        .path("/api/documents/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(documentUri))

                .route("workflow-service", r -> r
                        .path("/api/workflows/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(workflowUri))

                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(notificationUri))

                .route("metadata-service-v1", r -> r
                        .path("/api/v1/**")
                        .filters(f -> f
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(metadataUri))

                .route("metadata-service", r -> r
                        .path("/api/metadata/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(metadataUri))

                .route("storage-service", r -> r
                        .path("/api/storage/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config()))
                                .filter(adminRoleGatewayFilter.apply(new AdminRoleGatewayFilter.Config())))
                        .uri(storageUri))

                .route("conversion-service", r -> r
                        .path("/api/conversions/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(conversionUri))

                .route("ai-summary-service", r -> r
                        .path("/api/ai-summary/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
                        .uri(aiSummaryUri))

                .build();
    }
}
