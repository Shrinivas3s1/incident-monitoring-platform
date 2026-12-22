package com.example.incident;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SNSEvent;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Invoked by a CloudWatch Logs subscription filter; SNS input is a fallback for replay/testing. */
public class LambdaHandler implements RequestHandler<Map<String,Object>, Map<String,Object>> {
    private final LogAnalyzer analyzer = new LogAnalyzer();
    private final ObjectMapper mapper = new ObjectMapper();
    @Override public Map<String,Object> handleRequest(Map<String,Object> event, Context context) {
        String data = String.valueOf(event.getOrDefault("log", event.getOrDefault("message", "")));
        // CloudWatch Logs subscription payload: base64(gzip(JSON({logEvents:[{message}]}))).
        Object awslogs = event.get("awslogs");
        if (awslogs instanceof Map<?,?> envelope && envelope.get("data") instanceof String encoded) {
            try (var gzip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)))) {
                Map<?,?> payload = mapper.readValue(gzip, Map.class);
                Object events = payload.get("logEvents");
                if (events instanceof List<?> list) data = String.join("\n", list.stream().filter(Map.class::isInstance).map(Map.class::cast).map(m -> String.valueOf(m.getOrDefault("message", ""))).toList());
            } catch (IOException e) { throw new IllegalArgumentException("Invalid CloudWatch Logs payload", e); }
        }
        Object records = event.get("Records");
        if (records instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?,?> rec) {
            Object sns = rec.get("Sns"); if (sns instanceof Map<?,?> s && s.get("Message") != null) data = String.valueOf(s.get("Message"));
        }
        var incidents = analyzer.analyze(data); String arn = System.getenv("SNS_TOPIC_ARN");
        if (!incidents.isEmpty() && arn != null && !arn.isBlank()) {
            SnsNotifier notifier = new SnsNotifier(arn); incidents.forEach(notifier::send);
        }
        return Map.of("analyzed", true, "incidents", incidents.size());
    }
}
