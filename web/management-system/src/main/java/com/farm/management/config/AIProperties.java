package com.farm.management.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public record AIProperties(
        String faceUrl,
        String clothesUrl,
        String apiKey
) {
}
