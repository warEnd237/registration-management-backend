package com.project.registration_management_backend.workflow.repository;

import com.project.registration_management_backend.workflow.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {
    
    List<AuditLog> findByTargetTypeAndTargetIdOrderByTimestampDesc(String targetType, String targetId);
    
    List<AuditLog> findByActorIdOrderByTimestampDesc(String actorId);
    
    List<AuditLog> findByTimestampBetweenOrderByTimestampDesc(LocalDateTime start, LocalDateTime end);
    
    List<AuditLog> findByActionAndTimestampAfterOrderByTimestampDesc(String action, LocalDateTime after);
}
