package com.qualiged.gateway.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.web.reactive.config.WebFluxConfigurer;

/**
 * Les uploads multipart (ex. {@code /api/conversions/convert-upload}) dépassent vite la limite
 * par défaut des codecs WebFlux (~256 Ko), ce qui provoque {@code DataBufferLimitException} → HTTP 500.
 */
@Configuration
public class GatewayWebFluxCodecConfig implements WebFluxConfigurer {

    private static final int FIFTY_MB = 50 * 1024 * 1024;

    @Override
    public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
        configurer.defaultCodecs().maxInMemorySize(FIFTY_MB);
    }
}
