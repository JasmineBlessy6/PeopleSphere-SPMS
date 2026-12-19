package com.peoplesphere.spms.security;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.User;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public AppUserDetailsService(UserRepository users) { this.users = users; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        if (login == null || login.isBlank()) throw new UsernameNotFoundException("blank");
        User u = users.findByLogin(login.trim()).orElseThrow(() -> new UsernameNotFoundException("not found"));
        return toDetails(u);
    }

    public static AppUserDetails toDetails(User u) {
        Employee e = u.getEmployee();
        boolean active = u.isEnabled() && e.getStatus() == EmploymentStatus.ACTIVE;
        return new AppUserDetails(u.getId(), e.getId(), u.getUsername(), u.getPasswordHash(), u.getRole(), active, e.getFullName(), e.getEmail());
    }
}
