package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.Role;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Login account. Kept separate from the Employee profile; exactly one account per employee. */
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @OneToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id", nullable = false, unique = true)
    private Employee employee;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}
    public User(String username, String passwordHash, Role role, Employee employee) {
        this.username = username; this.passwordHash = passwordHash; this.role = role; this.employee = employee;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; } public void setUsername(String v) { this.username = v; }
    public String getPasswordHash() { return passwordHash; } public void setPasswordHash(String v) { this.passwordHash = v; }
    public Role getRole() { return role; } public void setRole(Role v) { this.role = v; }
    public boolean isEnabled() { return enabled; } public void setEnabled(boolean v) { this.enabled = v; }
    public Employee getEmployee() { return employee; } public void setEmployee(Employee v) { this.employee = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
