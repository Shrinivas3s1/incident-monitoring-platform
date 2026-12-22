package com.example.incident;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/incidents")
public class IncidentApi {
    private final IncidentRepository repository; private final LogAnalyzer analyzer = new LogAnalyzer();
    public IncidentApi(IncidentRepository repository){this.repository=repository;}
    @GetMapping public List<IncidentEntity> list(){return repository.findAllByOrderByOccurredAtDesc();}
    @GetMapping("/summary") public Map<String,Object> summary(){return Map.of("total",repository.count(),"open",repository.countByStatus("OPEN"),"resolved",repository.countByStatus("RESOLVED"));}
    @PostMapping("/ingest") public Map<String,Object> ingest(@RequestBody Map<String,String> body){var incidents=analyzer.analyze(body.getOrDefault("logs","")); var saved=repository.saveAll(incidents.stream().map(IncidentEntity::new).toList()); return Map.of("created",saved.size(),"incidents",saved);}
    @PatchMapping("/{id}/resolve") public IncidentEntity resolve(@PathVariable Long id){var i=repository.findById(id).orElseThrow();i.setStatus("RESOLVED");return repository.save(i);}
}
