package com.qualiged.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Downstream service base URLs. Override via env for Docker (e.g. {@code GATEWAY_URI_AUTH=http://auth-service:8081}).
 */
@Data
@ConfigurationProperties(prefix = "gateway.uri")
public class GatewayUriProperties {

    private String auth = "http://localhost:8081";
    private String user = "http://localhost:8082";
    private String document = "http://localhost:8083";
    private String workflow = "http://localhost:8084";
    private String notification = "http://localhost:8085";
    private String conversion = "http://localhost:8086";
}
