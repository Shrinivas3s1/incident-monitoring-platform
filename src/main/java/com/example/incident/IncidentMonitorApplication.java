package com.example.incident;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;

import java.util.function.Consumer;

@SpringBootApplication(proxyBeanMethods = false)
public class IncidentMonitorApplication {
    public static void main(String[] args) {
        start(args);
    }

    static ConfigurableApplicationContext start(String... args) {
        return new SpringApplicationBuilder(IncidentMonitorApplication.class)
                .web(WebApplicationType.NONE)
                .run(args);
    }

    @Bean
    SnsClient snsClient(@Value("${aws.region}") String region) {
        return SnsClient.builder()
                .region(Region.of(region))
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    @Bean
    Consumer<String> alertPublisher(SnsClient sns, @Value("${alert.topic.arn}") String topicArn) {
        return message -> sns.publish(request -> request
                .topicArn(topicArn)
                .subject("Incident alert: application errors")
                .message(message));
    }
}
