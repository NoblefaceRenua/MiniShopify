package org.example.minishopify.config;

import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MongoClientConfiguration {
    @Bean
    MongoClientSettingsBuilderCustomizer reviewTimeouts(
            @Value("${app.reviews.timeout-ms:3000}") int timeoutMs) {
        return builder -> builder
                .applyToClusterSettings(settings -> settings
                        .serverSelectionTimeout(timeoutMs, TimeUnit.MILLISECONDS))
                .applyToSocketSettings(settings -> settings
                        .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                        .readTimeout(timeoutMs, TimeUnit.MILLISECONDS));
    }
}
