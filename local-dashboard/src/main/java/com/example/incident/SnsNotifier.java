package com.example.incident;

import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

public final class SnsNotifier {
    private final String topicArn;
    public SnsNotifier(String topicArn) { this.topicArn = topicArn; }
    public void send(Incident incident) {
        if (topicArn == null || topicArn.isBlank()) throw new IllegalStateException("SNS_TOPIC_ARN is required");
        try (SnsClient sns = SnsClient.create()) {
            sns.publish(PublishRequest.builder().topicArn(topicArn).subject("Incident: " + incident.severity() + " / " + incident.service()).message(incident.toAlert()).build());
        }
    }
}
