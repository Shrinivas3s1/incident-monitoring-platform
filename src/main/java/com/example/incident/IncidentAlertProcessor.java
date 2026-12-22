package com.example.incident;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

@Service
class IncidentAlertProcessor {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final Consumer<String> publish;

    IncidentAlertProcessor(Consumer<String> publish) {
        this.publish = publish;
    }

    void process(Map<String, Map<String, String>> event) {
        String data = event.getOrDefault("awslogs", Map.of()).get("data");
        if (data == null) {
            throw new IllegalArgumentException("Missing CloudWatch Logs payload");
        }

        JsonNode batch;
        byte[] compressed = Base64.getDecoder().decode(data);
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            batch = JSON.readTree(gzip);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the CloudWatch Logs batch", exception);
        }

        if ("CONTROL_MESSAGE".equals(batch.path("messageType").asText())) {
            return;
        }
        JsonNode errors = batch.path("logEvents");
        if (!"DATA_MESSAGE".equals(batch.path("messageType").asText()) || !errors.isArray()) {
            throw new IllegalArgumentException("Unexpected CloudWatch Logs batch");
        }
        if (!errors.isEmpty()) {
            publish.accept("""
                    Matching error logs: %d
                    CloudWatch log group: %s
                    Log stream: %s

                    Open the log stream in CloudWatch to investigate.
                    """.formatted(errors.size(), batch.path("logGroup").asText(),
                    batch.path("logStream").asText()));
        }
    }
}
