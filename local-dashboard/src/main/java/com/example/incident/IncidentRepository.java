package com.example.incident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface IncidentRepository extends JpaRepository<IncidentEntity,Long> { List<IncidentEntity> findAllByOrderByOccurredAtDesc(); long countByStatus(String status); }
