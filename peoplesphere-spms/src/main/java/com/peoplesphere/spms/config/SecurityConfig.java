package com.peoplesphere.spms.config;

import com.peoplesphere.spms.enums.Role;
import com.peoplesphere.spms.repository.UserRepository;
import com.peoplesphere.spms.security.AccountInactiveException;
import com.peoplesphere.spms.security.LiveAccountFilter;
import com.peoplesphere.spms.security.RoleAwareAuthenticationProvider;
import com.peoplesphere.spms.security.RoleMismatchException;
import com.peoplesphere.spms.security.SpmsAuthenticationDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.authentication.AuthenticationDetailsSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** BCrypt with work factor 12. */
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService uds, PasswordEncoder encoder) {
        return new RoleAwareAuthenticationProvider(uds, encoder);
    }

    @Bean
    public AuthenticationDetailsSource<HttpServletRequest, SpmsAuthenticationDetails> detailsSource() {
        return SpmsAuthenticationDetails::new;
    }

    @Bean
    public AuthenticationSuccessHandler successHandler() {
        return (request, response, authentication) -> {
            boolean hr = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + Role.HR.name()));
            response.sendRedirect(request.getContextPath() + (hr ? "/hr/dashboard" : "/employee/dashboard"));
        };
    }

    @Bean
    public AuthenticationFailureHandler failureHandler() {
        return (request, response, ex) -> {
            String type = "HR".equalsIgnoreCase(request.getParameter("loginType")) ? "HR" : "EMPLOYEE";
            String error = ex instanceof RoleMismatchException ? "role"
                    : ex instanceof AccountInactiveException ? "inactive" : "invalid";
            response.sendRedirect(request.getContextPath() + "/login?error=" + error + "&type=" + type);
        };
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AuthenticationProvider provider, UserRepository userRepository,
                                           AuthenticationDetailsSource<HttpServletRequest, SpmsAuthenticationDetails> detailsSource,
                                           AuthenticationSuccessHandler successHandler,
                                           AuthenticationFailureHandler failureHandler) throws Exception {
        http
            // Only our role-aware provider is used (no parent manager that could skip the role check).
            .authenticationManager(new ProviderManager(provider))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .requestMatchers("/login", "/forgot-password", "/error", "/access-denied").permitAll()
                .requestMatchers("/hr/**").hasRole(Role.HR.name())
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .authenticationDetailsSource(detailsSource)
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID"))
            // Session fixation protection: a new session id is issued on login.
            .sessionManagement(sm -> sm.sessionFixation(fix -> fix.migrateSession()))
            .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"))
            .addFilterBefore(new LiveAccountFilter(userRepository), AuthorizationFilter.class);
        // CSRF protection stays enabled (default) for every state-changing request.
        return http.build();
    }
}
