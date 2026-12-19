package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.LeaveApplyForm;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.LeaveBalance;
import com.peoplesphere.spms.entity.LeaveRequest;
import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.enums.LeaveType;
import com.peoplesphere.spms.enums.NotificationType;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.LeaveBalanceRepository;
import com.peoplesphere.spms.repository.LeaveRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Leave balance model: totalDays = yearly allowance, pendingDays = reserved by PENDING requests,
 * usedDays = consumed by APPROVED requests. Available = total - used - pending.
 * Every balance change happens inside a transaction while holding a row lock, so a request can never be
 * deducted twice and two concurrent requests cannot over-spend the balance.
 */
@Service
public class LeaveService {
    private final LeaveRequestRepository requests;
    private final LeaveBalanceRepository balances;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    @Value("${spms.leave.casual-days:12}") private int casualDays;
    @Value("${spms.leave.sick-days:10}") private int sickDays;
    @Value("${spms.leave.earned-days:15}") private int earnedDays;

    public LeaveService(LeaveRequestRepository requests, LeaveBalanceRepository balances, NotificationService notifications,
                        AuditService audit, Clock clock) {
        this.requests = requests; this.balances = balances; this.notifications = notifications; this.audit = audit; this.clock = clock;
    }

    private int allocation(LeaveType t) {
        return switch (t) { case CASUAL -> casualDays; case SICK -> sickDays; case EARNED -> earnedDays; case UNPAID -> 0; };
    }

    private LeaveBalance getOrCreate(Employee e, LeaveType t, int year, boolean lock) {
        var existing = lock ? balances.findForUpdate(e.getId(), t, year)
                            : balances.findByEmployeeIdAndLeaveTypeAndBalanceYear(e.getId(), t, year);
        return existing.orElseGet(() -> balances.save(new LeaveBalance(e, t, year, allocation(t))));
    }

    /** Returns (creating if missing) the balances of all tracked leave types for the year. */
    @Transactional
    public List<LeaveBalance> ensureBalances(Employee e, int year) {
        List<LeaveBalance> list = new ArrayList<>();
        for (LeaveType t : LeaveType.values()) if (t.isTracked()) list.add(getOrCreate(e, t, year, false));
        return list;
    }

    /** Counts Monday-Friday days in the inclusive range. Public holidays are not modelled. */
    public static int workingDays(LocalDate start, LocalDate end) {
        int n = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) n++;
        }
        return n;
    }

    @Transactional
    public LeaveRequest apply(Employee emp, LeaveApplyForm f) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = f.getStartDate(), end = f.getEndDate();
        if (end.isBefore(start)) throw new BusinessException("End date cannot be before the start date.");
        if (start.isBefore(today)) throw new BusinessException("Start date cannot be in the past.");
        if (start.getYear() != end.getYear()) throw new BusinessException("A request must start and end in the same calendar year. Please submit separate requests.");
        int days = workingDays(start, end);
        if (days == 0) throw new BusinessException("The selected dates fall only on weekends. Choose at least one working day.");
        if (requests.countOverlapping(emp.getId(), List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED), start, end) > 0) {
            throw new BusinessException("These dates overlap with an existing pending or approved leave request.");
        }
        LeaveType type = f.getLeaveType();
        if (type.isTracked()) {
            LeaveBalance b = getOrCreate(emp, type, start.getYear(), true);
            if (b.getAvailableDays() < days) {
                throw new BusinessException("Insufficient " + type.getLabel() + " balance. Available: " + b.getAvailableDays() + " day(s), requested: " + days + ".");
            }
            b.setPendingDays(b.getPendingDays() + days);
        }
        LeaveRequest r = new LeaveRequest();
        r.setEmployee(emp); r.setLeaveType(type); r.setStartDate(start); r.setEndDate(end); r.setDays(days);
        r.setReason(f.getReason().trim()); r.setStatus(LeaveStatus.PENDING); r.setAppliedAt(LocalDateTime.now(clock));
        requests.save(r);

        notifications.send(emp, NotificationType.LEAVE, "Leave request submitted",
                type.getLabel() + " for " + days + " working day(s) is awaiting approval.", "/my/leaves");
        notifications.sendToHrApprovers(emp, NotificationType.LEAVE, "Pending leave request",
                emp.getFullName() + " (" + emp.getEmployeeCode() + ") requested " + days + " day(s) of " + type.getLabel() + ".", "/hr/leaves?status=PENDING");
        audit.log(emp, "LEAVE_APPLIED", "LeaveRequest", r.getId(), emp.getEmployeeCode() + " applied for " + type.getLabel() + " " + start + " to " + end);
        return r;
    }

    /** Employee cancels: PENDING releases the reservation; a future APPROVED leave restores the used days. */
    @Transactional
    public LeaveRequest cancel(Long requestId, Employee emp) {
        LeaveRequest r = requests.findByIdForUpdate(requestId).orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        if (!r.getEmployee().getId().equals(emp.getId())) throw new AccessDeniedException("Not your leave request");
        LocalDate today = LocalDate.now(clock);
        if (r.getStatus() == LeaveStatus.PENDING) {
            if (r.getLeaveType().isTracked()) {
                LeaveBalance b = getOrCreate(emp, r.getLeaveType(), r.getStartDate().getYear(), true);
                b.setPendingDays(Math.max(0, b.getPendingDays() - r.getDays()));
            }
        } else if (r.getStatus() == LeaveStatus.APPROVED) {
            if (!r.getStartDate().isAfter(today)) throw new BusinessException("Approved leave that has already started cannot be cancelled.");
            if (r.getLeaveType().isTracked()) {
                LeaveBalance b = getOrCreate(emp, r.getLeaveType(), r.getStartDate().getYear(), true);
                b.setUsedDays(Math.max(0, b.getUsedDays() - r.getDays()));
            }
            if (r.getReviewedBy() != null) {
                notifications.send(r.getReviewedBy(), NotificationType.LEAVE, "Approved leave cancelled",
                        emp.getFullName() + " cancelled approved leave starting " + r.getStartDate() + ".", "/hr/leaves");
            }
        } else {
            throw new BusinessException("Only pending or future approved requests can be cancelled.");
        }
        r.setStatus(LeaveStatus.CANCELLED);
        notifications.send(emp, NotificationType.LEAVE, "Leave request cancelled", "Your " + r.getLeaveType().getLabel() + " request was cancelled.", "/my/leaves");
        audit.log(emp, "LEAVE_CANCELLED", "LeaveRequest", r.getId(), emp.getEmployeeCode() + " cancelled leave request #" + r.getId());
        return r;
    }

    /** HR approval / rejection. Self-review is blocked; another HR administrator must act as approver. */
    @Transactional
    @PreAuthorize("hasRole('HR')")
    public LeaveRequest review(Long requestId, Employee reviewer, boolean approve, String comment) {
        LeaveRequest r = requests.findByIdForUpdate(requestId).orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        if (r.getEmployee().getId().equals(reviewer.getId())) {
            throw new BusinessException("You cannot approve or reject your own leave request. Another HR administrator must review it.");
        }
        if (r.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException("This request has already been " + r.getStatus().getLabel().toLowerCase() + ".");
        }
        String note = comment == null ? "" : comment.trim();
        if (!approve && note.isEmpty()) throw new BusinessException("A comment is required when rejecting a request.");
        if (note.length() > 500) throw new BusinessException("Comment must not exceed 500 characters.");

        if (r.getLeaveType().isTracked()) {
            LeaveBalance b = getOrCreate(r.getEmployee(), r.getLeaveType(), r.getStartDate().getYear(), true);
            b.setPendingDays(Math.max(0, b.getPendingDays() - r.getDays()));
            if (approve) b.setUsedDays(b.getUsedDays() + r.getDays());
        }
        r.setStatus(approve ? LeaveStatus.APPROVED : LeaveStatus.REJECTED);
        r.setReviewedBy(reviewer);
        r.setReviewedAt(LocalDateTime.now(clock));
        r.setReviewComment(note.isEmpty() ? null : note);

        notifications.send(r.getEmployee(), NotificationType.LEAVE, approve ? "Leave approved" : "Leave rejected",
                "Your " + r.getLeaveType().getLabel() + " request (" + r.getStartDate() + " to " + r.getEndDate() + ") was "
                        + (approve ? "approved" : "rejected") + " by " + reviewer.getFullName() + "." + (note.isEmpty() ? "" : " Comment: " + note), "/my/leaves");
        audit.log(reviewer, approve ? "LEAVE_APPROVED" : "LEAVE_REJECTED", "LeaveRequest", r.getId(),
                reviewer.getEmployeeCode() + (approve ? " approved " : " rejected ") + "leave #" + r.getId() + " of " + r.getEmployee().getEmployeeCode());
        return r;
    }

    // ---------- queries ----------
    @Transactional(readOnly = true)
    public Page<LeaveRequest> search(String q, Long deptId, LeaveStatus status, LeaveType type, int page) {
        return requests.search(status, type, q == null ? "" : q.trim(), deptId, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequest> mine(Long employeeId, int page) {
        return requests.findByEmployeeIdOrderByAppliedAtDesc(employeeId, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> myPending(Long employeeId) {
        return requests.findByEmployeeIdAndStatusOrderByStartDateAsc(employeeId, LeaveStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long pendingCount() { return requests.countByStatus(LeaveStatus.PENDING); }

    @Transactional(readOnly = true)
    public List<LeaveRequest> allPending() { return requests.findByStatusOrderByAppliedAtAsc(LeaveStatus.PENDING); }

    @Transactional(readOnly = true)
    public boolean isOnApprovedLeave(Long employeeId, LocalDate date) {
        return requests.existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(employeeId, LeaveStatus.APPROVED, date, date);
    }

    @Transactional(readOnly = true)
    public Map<LeaveStatus, Long> statusStatistics() {
        Map<LeaveStatus, Long> m = new EnumMap<>(LeaveStatus.class);
        for (LeaveStatus s : LeaveStatus.values()) m.put(s, 0L);
        for (Object[] row : requests.countGroupedByStatus()) m.put((LeaveStatus) row[0], (Long) row[1]);
        return m;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> overlappingRange(LocalDate from, LocalDate to) { return requests.findOverlappingRange(from, to); }
}
