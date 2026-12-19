package com.peoplesphere.spms.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

/** Captures which login option (HR / EMPLOYEE) the user selected on the login page. */
public class SpmsAuthenticationDetails extends WebAuthenticationDetails {
    private static final long serialVersionUID = 1L;
    private final String loginType;

    public SpmsAuthenticationDetails(HttpServletRequest request) {
        super(request);
        String t = request.getParameter("loginType");
        this.loginType = t == null ? "" : t.trim().toUpperCase();
    }

    public String getLoginType() { return loginType; }
}
