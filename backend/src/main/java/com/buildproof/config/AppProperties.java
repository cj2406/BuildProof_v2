package com.buildproof.config;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** All settings come from application.yml / environment variables. Secrets are never in the repo. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Google google,
        Cors cors,
        Auth auth,
        Judge0 judge0,
        RateLimit rateLimit,
        boolean seedSampleData) {

    public record Jwt(String secret, int accessTokenMinutes, int maxSessionHours) {}

    public record Google(String clientId) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Auth(List<String> adminEmails, boolean devLoginEnabled) {}

    public record Judge0(
            String baseUrl,
            String authToken,
            int connectTimeoutMs,
            int readTimeoutMs,
            int cpuTimeLimitSeconds,
            int wallTimeLimitSeconds,
            int memoryLimitKb,
            int largeMemoryLimitKb,
            int maxOutputKb,
            int maxOutputChars,
            Map<String, Integer> languageIds) {}

    public record RateLimit(int perMinute) {}
}
