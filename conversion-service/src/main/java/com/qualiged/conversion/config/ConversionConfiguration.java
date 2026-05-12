package com.qualiged.conversion.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ConversionProperties.class)
public class ConversionConfiguration {
}
