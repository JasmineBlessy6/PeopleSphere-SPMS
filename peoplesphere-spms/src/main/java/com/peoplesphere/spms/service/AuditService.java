package com.peoplesphere.spms.service;

import com.peoplesphere.spms.entity.AuditLog;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    private final Clock clock;

    public AuditService(AuditLogRepository repo, Clock clock) { this.repo = repo; this.clock = clock; }

    @Transactional
    public void log(Employee actor, String action, String entityType, Long entityId, String details) {
        repo.save(new AuditLog(actor, action, entityType, entityId, details, LocalDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public List<AuditLog> recent() { return repo.findTop8ByOrderByCreatedAtDesc(); }
}
