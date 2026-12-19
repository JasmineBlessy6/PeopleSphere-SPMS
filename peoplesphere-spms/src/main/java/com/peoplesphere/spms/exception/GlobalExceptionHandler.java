package com.peoplesphere.spms.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

/**
 * Converts business-rule violations into a flash error message and sends the user back
 * to the page they came from. Access-denied and 404 errors are handled by Spring Security / Boot.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException ex, HttpServletRequest request) {
        return flashAndBack(ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return flashAndBack("This action conflicts with existing data (for example a duplicate record). Please refresh and try again.", request);
    }

    private String flashAndBack(String message, HttpServletRequest request) {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", message);
        return "redirect:" + safeReferer(request);
    }

    /** Only same-site path + query from the Referer header is used, preventing open redirects. */
    private String safeReferer(HttpServletRequest request) {
        String ref = request.getHeader("Referer");
        if (ref != null) {
            try {
                URI uri = URI.create(ref);
                String path = uri.getRawPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return path + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException ignored) {
                // fall through to default
            }
        }
        return "/dashboard";
    }
}
