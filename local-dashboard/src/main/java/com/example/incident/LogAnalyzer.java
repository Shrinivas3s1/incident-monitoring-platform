package com.example.incident;

import java.time.Instant;
import java.util.*;
import java.util.regex.*;

/** Parses one JSON log object per line; only ERROR/CRITICAL events become incidents. */
public final class LogAnalyzer {
    private static final Pattern FIELD = Pattern.compile("\"(timestamp|level|service|message)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    public List<Incident> analyze(String text) {
        List<Incident> found = new ArrayList<>();
        for (String line : text.split("\\R")) {
            Map<String,String> fields = new HashMap<>(); Matcher m = FIELD.matcher(line);
            while (m.find()) fields.put(m.group(1), unescape(m.group(2)));
            String level = fields.getOrDefault("level", "").toUpperCase(Locale.ROOT);
            if (level.equals("ERROR") || level.equals("CRITICAL"))
                found.add(new Incident(level, fields.getOrDefault("service", "unknown"), fields.getOrDefault("message", "Incident detected"), fields.getOrDefault("timestamp", Instant.now().toString())));
        }
        return found;
    }
    private String unescape(String s) { return s.replace("\\\"", "\"").replace("\\n", " ").replace("\\\\", "\\"); }
}
