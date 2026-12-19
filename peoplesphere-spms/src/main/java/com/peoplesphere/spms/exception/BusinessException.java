package com.peoplesphere.spms.exception;

/** A rule of the system was violated; the message is safe to show to the user. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
