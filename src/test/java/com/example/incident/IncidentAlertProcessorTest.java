package com.example.incident;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IncidentAlertProcessorTest {
    private final ArrayList<String> messages = new ArrayList<>();
    private final IncidentAlertProcessor processor = new IncidentAlertProcessor(messages::add);

    @Test
    void sendsOneSummaryForTheWholeBatch() throws IOException {
        processor.process(subscriptionEvent("""
                {
                  "messageType": "DATA_MESSAGE",
                  "logGroup": "/demo/application",
                  "logStream": "backend",
                  "logEvents": [
                    {"message": "ERROR customer details"},
                    {"message": "ERROR request timed out"}
                  ]
                }
                """));

        assertEquals(1, messages.size());
        String message = messages.get(0);
        assertTrue(message.contains("Matching error logs: 2"));
        assertTrue(message.contains("/demo/application"));
        assertTrue(message.contains("backend"));
        assertFalse(message.contains("customer details"));
    }

    @Test
    void skipsControlMessages() throws IOException {
        processor.process(subscriptionEvent("""
                {"messageType": "CONTROL_MESSAGE"}
                """));
        assertTrue(messages.isEmpty());
    }

    @Test
    void springBootWiresTheProcessorWithoutAwsCredentials() {
        try (var application = IncidentMonitorApplication.start(
                "--aws.region=us-east-1", "--alert.topic.arn=arn:aws:sns:us-east-1:123456789012:demo")) {
            assertNotNull(application.getBean(IncidentAlertProcessor.class));
        }
    }

    private static Map<String, Map<String, String>> subscriptionEvent(String json) throws IOException {
        var compressed = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(compressed)) {
            gzip.write(json.getBytes(StandardCharsets.UTF_8));
        }
        return Map.of("awslogs", Map.of("data", Base64.getEncoder().encodeToString(compressed.toByteArray())));
    }
}
