package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.EmployeeForm;
import com.peoplesphere.spms.dto.PasswordChangeForm;
import com.peoplesphere.spms.dto.ProfileForm;
import com.peoplesphere.spms.entity.Department;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.User;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.enums.NotificationType;
import com.peoplesphere.spms.enums.Role;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.DepartmentRepository;
import com.peoplesphere.spms.repository.EmployeeRepository;
import com.peoplesphere.spms.repository.UserRepository;
import com.peoplesphere.spms.util.PasswordPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmployeeService {
    private final EmployeeRepository employees;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder encoder;
    private final LeaveService leaveService;
    private final NotificationService notifications;
    private final AuditService audit;

    public EmployeeService(EmployeeRepository employees, UserRepository users, DepartmentRepository departments,
                           PasswordEncoder encoder, LeaveService leaveService, NotificationService notifications, AuditService audit) {
        this.employees = employees; this.users = users; this.departments = departments; this.encoder = encoder;
        this.leaveService = leaveService; this.notifications = notifications; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<Employee> search(String q, Long departmentId, EmploymentStatus status, int page) {
        return employees.search(q == null ? "" : q.trim(), departmentId, status, PageRequest.of(Math.max(page, 0), 10));
    }

    @Transactional(readOnly = true)
    public Employee get(Long id) {
        return employees.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
    }

    @Transactional(readOnly = true)
    public List<Employee> activeEmployees() { return employees.findByStatusOrderByFullNameAsc(EmploymentStatus.ACTIVE); }

    /** Generates the next unique code: HR001, HR002... for HR role and EMP001, EMP002... for employees. */
    public String nextCode(Role role) {
        String prefix = role == Role.HR ? "HR" : "EMP";
        int max = 0;
        for (String code : employees.findCodesByPrefix(prefix)) {
            String digits = code.substring(prefix.length());
            if (digits.matches("\\d+")) max = Math.max(max, Integer.parseInt(digits));
        }
        return prefix + String.format("%03d", max + 1);
    }

    @Transactional
    public Employee create(EmployeeForm f, Employee actor) {
        String email = f.getEmail().trim();
        if (employees.existsByEmailIgnoreCase(email)) throw new BusinessException("An employee with this email already exists.");
        String pwError = PasswordPolicy.validate(f.getInitialPassword());
        if (pwError != null) throw new BusinessException("Initial password: " + pwError);
        Department dept = departments.findById(f.getDepartmentId()).orElseThrow(() -> new BusinessException("Selected department does not exist."));

        Employee e = new Employee();
        e.setEmployeeCode(nextCode(f.getRole()));
        apply(e, f, dept);
        e.setStatus(EmploymentStatus.ACTIVE);
        employees.save(e);

        User u = new User(e.getEmployeeCode(), encoder.encode(f.getInitialPassword()), f.getRole(), e);
        users.save(u);
        e.setUser(u);

        leaveService.ensureBalances(e, java.time.LocalDate.now().getYear());
        notifications.send(e, NotificationType.SYSTEM, "Welcome to PeopleSphere",
                "Your account " + e.getEmployeeCode() + " has been created. Please change your password after your first login.", "/profile/password");
        audit.log(actor, "EMPLOYEE_CREATED", "Employee", e.getId(), "Created " + e.getEmployeeCode() + " (" + e.getFullName() + ") with role " + f.getRole());
        return e;
    }

    @Transactional
    public Employee update(Long id, EmployeeForm f, Employee actor) {
        Employee e = get(id);
        String email = f.getEmail().trim();
        if (employees.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new BusinessException("Another employee already uses this email.");
        Department dept = departments.findById(f.getDepartmentId()).orElseThrow(() -> new BusinessException("Selected department does not exist."));
        User u = users.findByEmployeeId(id).orElseThrow(() -> new BusinessException("Login account missing for this employee."));

        boolean self = actor.getId().equals(id);
        if (self && f.getRole() != u.getRole()) throw new BusinessException("You cannot change your own system role.");
        if (self && f.getStatus() == EmploymentStatus.INACTIVE) throw new BusinessException("You cannot deactivate your own account.");
        boolean roleChanged = f.getRole() != u.getRole();

        apply(e, f, dept);
        e.setStatus(f.getStatus());
        u.setRole(f.getRole());
        u.setEnabled(f.getStatus() == EmploymentStatus.ACTIVE);
        audit.log(actor, "EMPLOYEE_UPDATED", "Employee", e.getId(),
                "Updated " + e.getEmployeeCode() + (roleChanged ? " (role changed to " + f.getRole() + ")" : ""));
        return e;
    }

    @Transactional
    public void deactivate(Long id, Employee actor) {
        if (actor.getId().equals(id)) throw new BusinessException("You cannot deactivate your own account.");
        Employee e = get(id);
        User u = users.findByEmployeeId(id).orElseThrow(() -> new BusinessException("Login account missing for this employee."));
        e.setStatus(EmploymentStatus.INACTIVE);
        u.setEnabled(false);
        audit.log(actor, "EMPLOYEE_DEACTIVATED", "Employee", id, "Deactivated " + e.getEmployeeCode() + ". Historical records preserved.");
    }

    @Transactional
    public void reactivate(Long id, Employee actor) {
        Employee e = get(id);
        User u = users.findByEmployeeId(id).orElseThrow(() -> new BusinessException("Login account missing for this employee."));
        e.setStatus(EmploymentStatus.ACTIVE);
        u.setEnabled(true);
        audit.log(actor, "EMPLOYEE_REACTIVATED", "Employee", id, "Reactivated " + e.getEmployeeCode());
    }

    @Transactional
    public void resetPassword(Long id, String newPassword, Employee actor) {
        String err = PasswordPolicy.validate(newPassword);
        if (err != null) throw new BusinessException(err);
        Employee e = get(id);
        User u = users.findByEmployeeId(id).orElseThrow(() -> new BusinessException("Login account missing for this employee."));
        u.setPasswordHash(encoder.encode(newPassword));
        notifications.send(e, NotificationType.SYSTEM, "Password reset by HR",
                "HR has reset your password. Please change it after signing in.", "/profile/password");
        audit.log(actor, "PASSWORD_RESET", "Employee", id, "HR reset the password of " + e.getEmployeeCode());
    }

    /** Employees may edit only phone and address. */
    @Transactional
    public Employee updateContact(Employee self, ProfileForm f) {
        Employee e = get(self.getId());
        e.setPhone(f.getPhone().trim());
        e.setAddress(f.getAddress() == null || f.getAddress().isBlank() ? null : f.getAddress().trim());
        audit.log(e, "PROFILE_UPDATED", "Employee", e.getId(), e.getEmployeeCode() + " updated contact details");
        return e;
    }

    @Transactional
    public void changePassword(Employee self, PasswordChangeForm f) {
        User u = users.findByEmployeeId(self.getId()).orElseThrow(() -> new BusinessException("Login account missing."));
        if (!encoder.matches(f.getCurrentPassword(), u.getPasswordHash())) throw new BusinessException("Current password is incorrect.");
        if (!f.getNewPassword().equals(f.getConfirmPassword())) throw new BusinessException("New password and confirmation do not match.");
        String err = PasswordPolicy.validate(f.getNewPassword());
        if (err != null) throw new BusinessException(err);
        if (encoder.matches(f.getNewPassword(), u.getPasswordHash())) throw new BusinessException("New password must be different from the current password.");
        u.setPasswordHash(encoder.encode(f.getNewPassword()));
        audit.log(self, "PASSWORD_CHANGED", "Employee", self.getId(), self.getEmployeeCode() + " changed their password");
    }

    private void apply(Employee e, EmployeeForm f, Department dept) {
        e.setFullName(f.getFullName().trim());
        e.setEmail(f.getEmail().trim().toLowerCase());
        e.setPhone(f.getPhone().trim());
        e.setAddress(f.getAddress() == null || f.getAddress().isBlank() ? null : f.getAddress().trim());
        e.setDateOfBirth(f.getDateOfBirth());
        e.setDepartment(dept);
        e.setDesignation(f.getDesignation().trim());
        e.setDateOfJoining(f.getDateOfJoining());
        e.setBasicSalary(f.getBasicSalary());
    }
}
