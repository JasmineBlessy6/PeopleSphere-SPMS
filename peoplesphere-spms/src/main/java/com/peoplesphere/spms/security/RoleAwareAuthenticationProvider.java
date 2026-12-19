package com.peoplesphere.spms.security;

import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Password check first (no information leak), then: account must be active and the selected
 * login option (HR / EMPLOYEE) must equal the role stored in the database.
 */
public class RoleAwareAuthenticationProvider extends DaoAuthenticationProvider {

    public RoleAwareAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        super(userDetailsService);
        setPasswordEncoder(passwordEncoder);
    }

    @Override
    protected void additionalAuthenticationChecks(UserDetails userDetails, UsernamePasswordAuthenticationToken authentication)
            throws AuthenticationException {
        super.additionalAuthenticationChecks(userDetails, authentication); // BadCredentialsException on wrong password
        AppUserDetails user = (AppUserDetails) userDetails;
        if (!user.isActive()) {
            throw new AccountInactiveException("Account inactive");
        }
        String selected = "";
        if (authentication.getDetails() instanceof SpmsAuthenticationDetails d) {
            selected = d.getLoginType();
        }
        if (!user.getRole().name().equals(selected)) {
            throw new RoleMismatchException("Login option does not match the account role");
        }
    }
}
