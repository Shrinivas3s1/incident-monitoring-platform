package com.example.incident;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;

import java.util.Map;

public class IncidentAlertHandler implements RequestHandler<Map<String, Map<String, String>>, Void> {
    private final IncidentAlertProcessor processor = IncidentMonitorApplication.start()
            .getBean(IncidentAlertProcessor.class);

    @Override
    public Void handleRequest(Map<String, Map<String, String>> event, Context context) {
        processor.process(event);
        return null;
    }
}
