package com.buildproof.judge0;

import com.buildproof.config.AppProperties;
import com.buildproof.domain.Language;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The only class that talks to Judge0 (NFR-05: the browser never does). Uses the synchronous
 * "wait=true" submission endpoint and base64 to keep arbitrary program text safe in JSON.
 */
@Component
public class Judge0Client implements Judge0Executor {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Status(int id, String description) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(
            String stdout,
            String stderr,
            @JsonProperty("compile_output") String compileOutput,
            String message,
            String time,
            Integer memory,
            Status status) {}

    private final AppProperties.Judge0 cfg;
    private final RestClient http;

    public Judge0Client(AppProperties props, RestClient.Builder builder) {
        this.cfg = props.judge0();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(cfg.connectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(cfg.readTimeoutMs()));
        RestClient.Builder b = builder.baseUrl(cfg.baseUrl()).requestFactory(factory);
        if (cfg.authToken() != null && !cfg.authToken().isBlank()) {
            b = b.defaultHeader("X-Auth-Token", cfg.authToken());
        }
        this.http = b.build();
    }

    @Override
    public Judge0Result execute(Language language, String sourceCode, String stdin) {
        Integer languageId = cfg.languageIds().get(language.getId());
        if (languageId == null) {
            throw new IllegalStateException("No Judge0 language id configured for " + language.getId());
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("language_id", languageId);
        body.put("source_code", encode(sourceCode));
        body.put("stdin", encode(stdin == null ? "" : stdin));
        body.put("cpu_time_limit", cfg.cpuTimeLimitSeconds());
        body.put("wall_time_limit", cfg.wallTimeLimitSeconds());
        body.put("memory_limit", language == Language.JAVA || language == Language.JAVASCRIPT ? cfg.largeMemoryLimitKb() : cfg.memoryLimitKb());
        body.put("max_file_size", cfg.maxOutputKb());
        body.put("enable_network", false);

        Response r;
        try {
            r = http.post()
                    .uri("/submissions?base64_encoded=true&wait=true")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Response.class);
        } catch (RestClientException e) {
            throw new GraderUnavailableException("Judge0 request failed: " + e.getMessage(), e);
        }
        if (r == null || r.status() == null) {
            throw new GraderUnavailableException("Judge0 returned an empty response", null);
        }
        return new Judge0Result(
                r.status().id(), r.status().description(),
                clip(decode(r.stdout())), clip(decode(r.stderr())), clip(decode(r.compileOutput())),
                clip(decode(r.message())), toMillis(r.time()), r.memory());
    }

    private static String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String s) {
        if (s == null || s.isEmpty()) return "";
        // Judge0 wraps base64 at 76 columns, so use the MIME decoder which tolerates newlines.
        return new String(Base64.getMimeDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private String clip(String s) {
        int max = cfg.maxOutputChars();
        return s.length() <= max ? s : s.substring(0, max) + "\n... output truncated ...";
    }

    private static Integer toMillis(String seconds) {
        if (seconds == null || seconds.isBlank()) return null;
        try {
            return (int) Math.round(Double.parseDouble(seconds) * 1000);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
