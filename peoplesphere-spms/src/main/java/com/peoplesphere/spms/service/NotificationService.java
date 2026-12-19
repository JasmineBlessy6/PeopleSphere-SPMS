package com.peoplesphere.spms.service;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.Notification;
import com.peoplesphere.spms.entity.User;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.NotificationType;
import com.peoplesphere.spms.enums.Role;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.NotificationRepository;
import com.peoplesphere.spms.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final UserRepository users;
    private final Clock clock;

    public NotificationService(NotificationRepository repo, UserRepository users, Clock clock) {
        this.repo = repo; this.users = users; this.clock = clock;
    }

    @Transactional
    public void send(Employee to, NotificationType type, String title, String message, String link) {
        repo.save(new Notification(to, type, title, message, link, LocalDateTime.now(clock)));
    }

    /** Sends to every active HR administrator except the given employee (used for approval requests). */
    @Transactional
    public void sendToHrApprovers(Employee exclude, NotificationType type, String title, String message, String link) {
        for (User u : users.findByRoleAndEnabledTrue(Role.HR)) {
            Employee hr = u.getEmployee();
            if (hr.getStatus() != EmploymentStatus.ACTIVE) continue;
            if (exclude != null && hr.getId().equals(exclude.getId())) continue;
            send(hr, type, title, message, link);
        }
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long employeeId) { return repo.countByRecipientIdAndReadFlagFalse(employeeId); }

    @Transactional(readOnly = true)
    public Page<Notification> page(Long employeeId, int page) {
        return repo.findByRecipientIdOrderByCreatedAtDesc(employeeId, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public List<Notification> recent(Long employeeId) { return repo.findTop5ByRecipientIdOrderByCreatedAtDesc(employeeId); }

    /** Ownership enforced: employees can only mark their own notifications. */
    @Transactional
    public Notification markRead(Long id, Long employeeId) {
        Notification n = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getRecipient().getId().equals(employeeId)) throw new AccessDeniedException("Not your notification");
        n.setRead(true);
        return n;
    }

    @Transactional
    public void markAllRead(Long employeeId) { repo.markAllRead(employeeId); }
}
