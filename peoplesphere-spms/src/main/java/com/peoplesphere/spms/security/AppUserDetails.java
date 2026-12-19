package com.peoplesphere.spms.security;

import com.peoplesphere.spms.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Authenticated principal: login account plus a link to the employee profile. */
public class AppUserDetails implements UserDetails {
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final Long employeeId;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final boolean active;
    private final String fullName;
    private final String email;

    public AppUserDetails(Long userId, Long employeeId, String username, String passwordHash, Role role,
                          boolean active, String fullName, String email) {
        this.userId = userId; this.employeeId = employeeId; this.username = username; this.passwordHash = passwordHash;
        this.role = role; this.active = active; this.fullName = fullName; this.email = email;
    }

    public Long getUserId() { return userId; }
    public Long getEmployeeId() { return employeeId; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public boolean isHr() { return role == Role.HR; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_" + role.name())); }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    /** Account status is checked after the password so that inactive accounts are not revealed to guessers. */
    @Override public boolean isEnabled() { return true; }
}
