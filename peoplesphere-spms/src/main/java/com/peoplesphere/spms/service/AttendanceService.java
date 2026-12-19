package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.AttendanceCorrectionForm;
import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.AttendanceStatus;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.NotificationType;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.AttendanceRepository;
import com.peoplesphere.spms.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AttendanceService {
    private final AttendanceRepository attendance;
    private final EmployeeRepository employees;
    private final LeaveService leaveService;
    private final NotificationService notifications;
    private final AuditService audit;
    private final Clock clock;

    @Value("${spms.attendance.late-after:09:30}") private String lateAfterText;
    @Value("${spms.attendance.half-day-below-hours:4.0}") private BigDecimal halfDayBelowHours;

    public AttendanceService(AttendanceRepository attendance, EmployeeRepository employees, LeaveService leaveService,
                             NotificationService notifications, AuditService audit, Clock clock) {
        this.attendance = attendance; this.employees = employees; this.leaveService = leaveService;
        this.notifications = notifications; this.audit = audit; this.clock = clock;
    }

    /** Check-in uses the SERVER clock only; the client cannot supply a time. */
    @Transactional
    public Attendance checkIn(Employee emp) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        if (leaveService.isOnApprovedLeave(emp.getId(), today)) throw new BusinessException("You are on approved leave today, so check-in is not required.");
        Optional<Attendance> existing = attendance.findByEmployeeIdAndAttendanceDate(emp.getId(), today);
        Attendance a;
        if (existing.isPresent()) {
            a = existing.get();
            if (a.getCheckIn() != null) throw new BusinessException("You have already checked in today at " + a.getCheckIn().toLocalTime().withSecond(0).withNano(0) + ".");
        } else {
            a = new Attendance(emp, today, AttendanceStatus.PRESENT);
        }
        boolean late = now.toLocalTime().isAfter(LocalTime.parse(lateAfterText));
        a.setCheckIn(now);
        a.setStatus(late ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
        a.setRemarks(late ? "Checked in after " + lateAfterText : null);
        attendance.save(a);
        if (late) {
            notifications.send(emp, NotificationType.ATTENDANCE, "Late check-in recorded",
                    "You checked in after " + lateAfterText + " today and were marked Late.", "/my/attendance");
        }
        return a;
    }

    @Transactional
    public Attendance checkOut(Employee emp) {
        LocalDateTime now = LocalDateTime.now(clock);
        Attendance a = attendance.findByEmployeeIdAndAttendanceDate(emp.getId(), now.toLocalDate())
                .orElseThrow(() -> new BusinessException("You have not checked in today, so you cannot check out."));
        if (a.getCheckIn() == null) throw new BusinessException("You have not checked in today, so you cannot check out.");
        if (a.getCheckOut() != null) throw new BusinessException("You have already checked out today.");
        a.setCheckOut(now);
        a.setWorkHours(hoursBetween(a.getCheckIn(), now));
        if (a.getWorkHours().compareTo(halfDayBelowHours) < 0) {
            a.setStatus(AttendanceStatus.HALF_DAY);
            a.setRemarks("Worked less than " + halfDayBelowHours + " hours");
            notifications.send(emp, NotificationType.ATTENDANCE, "Half day recorded",
                    "You worked " + a.getWorkHours() + " hours today, which is below the half-day threshold.", "/my/attendance");
        }
        return a;
    }

    static BigDecimal hoursBetween(LocalDateTime in, LocalDateTime out) {
        long minutes = Duration.between(in, out).toMinutes();
        return BigDecimal.valueOf(Math.max(minutes, 0)).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    // ---------- HR operations ----------
    @Transactional
    public Attendance correct(Long id, AttendanceCorrectionForm f, Employee actor) {
        Attendance a = attendance.findById(id).orElseThrow(() -> new ResourceNotFoundException("Attendance record not found"));
        LocalDate date = a.getAttendanceDate();
        if (f.getStatus() != AttendanceStatus.ABSENT && f.getCheckInTime() == null) throw new BusinessException("Check-in time is required unless the status is Absent.");
        if (f.getCheckOutTime() != null && f.getCheckInTime() == null) throw new BusinessException("A check-out time needs a check-in time.");
        LocalDateTime in = f.getCheckInTime() == null ? null : LocalDateTime.of(date, f.getCheckInTime());
        LocalDateTime out = f.getCheckOutTime() == null ? null : LocalDateTime.of(date, f.getCheckOutTime());
        if (in != null && out != null && !out.isAfter(in)) throw new BusinessException("Check-out must be after check-in.");

        String before = a.getStatus() + " " + a.getCheckIn() + "-" + a.getCheckOut();
        a.setCheckIn(in); a.setCheckOut(out);
        a.setWorkHours(in != null && out != null ? hoursBetween(in, out) : null);
        a.setStatus(f.getStatus());
        a.setRemarks("HR correction: " + f.getReason().trim());
        a.setCorrected(true);
        audit.log(actor, "ATTENDANCE_CORRECTED", "Attendance", a.getId(),
                "Corrected " + a.getEmployee().getEmployeeCode() + " on " + date + ". Before: " + before + ". After: " + a.getStatus() + " " + in + "-" + out + ". Reason: " + f.getReason().trim());
        notifications.send(a.getEmployee(), NotificationType.ATTENDANCE, "Attendance corrected",
                "HR corrected your attendance for " + date + " (" + a.getStatus().getLabel() + ").", "/my/attendance");
        return a;
    }

    /** Creates ABSENT records for active employees with no record and no approved leave on a past/current weekday. */
    @Transactional
    public int generateAbsences(LocalDate date, Employee actor) {
        LocalDate today = LocalDate.now(clock);
        if (date.isAfter(today)) throw new BusinessException("Cannot mark absences for a future date.");
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) throw new BusinessException("The selected date is a weekend.");
        int created = 0;
        for (Employee e : employees.findByStatusOrderByFullNameAsc(EmploymentStatus.ACTIVE)) {
            if (e.getDateOfJoining().isAfter(date)) continue;
            if (attendance.findByEmployeeIdAndAttendanceDate(e.getId(), date).isPresent()) continue;
            if (leaveService.isOnApprovedLeave(e.getId(), date)) continue;
            Attendance a = new Attendance(e, date, AttendanceStatus.ABSENT);
            a.setRemarks("No check-in recorded");
            attendance.save(a);
            notifications.send(e, NotificationType.ATTENDANCE, "Marked absent", "You were marked absent on " + date + ".", "/my/attendance");
            created++;
        }
        audit.log(actor, "ABSENCES_GENERATED", "Attendance", null, "Marked " + created + " employee(s) absent for " + date);
        return created;
    }

    // ---------- queries ----------
    @Transactional(readOnly = true)
    public Optional<Attendance> today(Long employeeId) { return attendance.findByEmployeeIdAndAttendanceDate(employeeId, LocalDate.now(clock)); }

    @Transactional(readOnly = true)
    public Page<Attendance> history(Long employeeId, int page) {
        return attendance.findByEmployeeIdOrderByAttendanceDateDesc(employeeId, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public Attendance get(Long id) { return attendance.findById(id).orElseThrow(() -> new ResourceNotFoundException("Attendance record not found")); }

    @Transactional(readOnly = true)
    public Page<Attendance> search(LocalDate date, String q, Long deptId, AttendanceStatus status, int page) {
        return attendance.search(date, q == null ? "" : q.trim(), deptId, status, PageRequest.of(Math.max(page, 0), 15));
    }

    /** Summary of the employee's current month: counts per status plus total hours. */
    @Transactional(readOnly = true)
    public Map<String, Object> monthSummary(Long employeeId, YearMonth month) {
        List<Attendance> list = attendance.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(employeeId, month.atDay(1), month.atEndOfMonth());
        Map<AttendanceStatus, Integer> counts = new EnumMap<>(AttendanceStatus.class);
        for (AttendanceStatus s : AttendanceStatus.values()) counts.put(s, 0);
        BigDecimal hours = BigDecimal.ZERO;
        for (Attendance a : list) {
            counts.merge(a.getStatus(), 1, Integer::sum);
            if (a.getWorkHours() != null) hours = hours.add(a.getWorkHours());
        }
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("present", counts.get(AttendanceStatus.PRESENT)); m.put("late", counts.get(AttendanceStatus.LATE));
        m.put("halfDay", counts.get(AttendanceStatus.HALF_DAY)); m.put("absent", counts.get(AttendanceStatus.ABSENT));
        m.put("hours", hours);
        return m;
    }
}
