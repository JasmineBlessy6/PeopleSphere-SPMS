package com.peoplesphere.spms.security;

import org.springframework.security.core.AuthenticationException;

public class RoleMismatchException extends AuthenticationException {
    public RoleMismatchException(String msg) { super(msg); }
}
