package com.peoplesphere.spms.security;

import org.springframework.security.core.AuthenticationException;

public class AccountInactiveException extends AuthenticationException {
    public AccountInactiveException(String msg) { super(msg); }
}
