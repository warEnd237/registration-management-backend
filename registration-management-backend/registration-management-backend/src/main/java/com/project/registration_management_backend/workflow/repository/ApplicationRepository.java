package com.project.registration_management_backend.workflow.repository;

import com.project.registration_management_backend.workflow.entity.Application;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, String> {
    
    Page<Application> findByStatusOrderByPriorityScoreDesc(Application.ApplicationStatus status, Pageable pageable);
    
    Page<Application> findByStatusInOrderByPriorityScoreDesc(List<Application.ApplicationStatus> statuses, Pageable pageable);
    
    List<Application> findByAssignedAgent(String agentId);
    
    @Query("SELECT a.assignedAgent, COUNT(a) FROM Application a WHERE a.status IN ('PENDING', 'IN_REVIEW') GROUP BY a.assignedAgent")
    List<Object[]> getAgentLoadDistribution();
    
    @Query("SELECT COUNT(a) FROM Application a WHERE a.assignedAgent = ?1 AND a.status IN ('PENDING', 'IN_REVIEW')")
    Long getAgentActiveApplicationCount(String agentId);
    
    List<Application> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
}
