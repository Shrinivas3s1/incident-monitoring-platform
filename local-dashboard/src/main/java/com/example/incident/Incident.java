package com.example.incident;

public record Incident(String severity, String service, String message, String timestamp) {
    public String toAlert() { return "[%s] %s — %s\nDetected: %s".formatted(severity, service, message, timestamp); }
}
