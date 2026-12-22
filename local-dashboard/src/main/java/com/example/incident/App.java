package com.example.incident;

import java.nio.file.*;

/** Local demo: java -jar target/incident-monitor-1.0.0.jar sample-logs/backend.log */
public class App {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) { System.out.println("Usage: java -jar target/incident-monitor-1.0.0.jar <log-file> [--publish]"); return; }
        var incidents = new LogAnalyzer().analyze(Files.readString(Path.of(args[0])));
        System.out.println("Detected " + incidents.size() + " incident(s)");
        for (Incident incident : incidents) { System.out.println("\n" + incident.toAlert()); if (args.length > 1 && args[1].equals("--publish")) new SnsNotifier(System.getenv("SNS_TOPIC_ARN")).send(incident); }
    }
}
