package com.peoplesphere.spms.security;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.repository.EmployeeRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Resolves the employee profile of the logged-in user (HR users are employees too). */
@Service
public class CurrentUserService {

    private final EmployeeRepository employees;

    public CurrentUserService(EmployeeRepository employees) { this.employees = employees; }

    public AppUserDetails principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserDetails p)) {
            throw new AccessDeniedException("Not authenticated");
        }
        return p;
    }

    public Employee employee() {
        return employees.findById(principal().getEmployeeId()).orElseThrow(() -> new AccessDeniedException("Profile not found"));
    }
}
