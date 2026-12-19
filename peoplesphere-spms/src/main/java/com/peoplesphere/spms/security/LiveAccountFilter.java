package com.peoplesphere.spms.security;

import com.peoplesphere.spms.entity.User;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Re-validates the logged-in account on every request: if HR deactivated the account or changed its role
 * since login, the session is terminated immediately instead of waiting for it to expire.
 */
public class LiveAccountFilter extends OncePerRequestFilter {

    private final UserRepository users;

    public LiveAccountFilter(UserRepository users) { this.users = users; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String p = request.getRequestURI();
        return p.startsWith("/css/") || p.startsWith("/js/") || p.startsWith("/images/") || p.equals("/login") || p.equals("/logout");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails principal) {
            User current = users.findById(principal.getUserId()).orElse(null);
            boolean valid = current != null && current.isEnabled()
                    && current.getEmployee().getStatus() == EmploymentStatus.ACTIVE
                    && current.getRole() == principal.getRole();
            if (!valid) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login?error=invalid");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
