package com.example.incident;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="incidents")
public class IncidentEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private String severity; private String service; @Column(length=2000) private String message;
    private Instant occurredAt; private String status = "OPEN";
    protected IncidentEntity() {}
    public IncidentEntity(Incident i) { severity=i.severity(); service=i.service(); message=i.message(); try { occurredAt=Instant.parse(i.timestamp()); } catch(Exception e) { occurredAt=Instant.now(); } }
    public Long getId(){return id;} public String getSeverity(){return severity;} public String getService(){return service;} public String getMessage(){return message;} public Instant getOccurredAt(){return occurredAt;} public String getStatus(){return status;} public void setStatus(String s){status=s;}
}
