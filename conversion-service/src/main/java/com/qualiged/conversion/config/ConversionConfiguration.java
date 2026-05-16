package com.qualiged.conversion.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(ConversionProperties.class)
public class ConversionConfiguration {

    @Bean
    RestClient ocrRestClient(ConversionProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(15).toMillis());
        factory.setReadTimeout(Math.max(60_000, properties.getProcessTimeoutSeconds() * 1000));
        return RestClient.builder()
                .baseUrl(trimTrailingSlash(properties.getOcrServiceBaseUrl()))
                .requestFactory(factory)
                .build();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:8087";
        }
        String u = url.trim();
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        return u;
    }
}
