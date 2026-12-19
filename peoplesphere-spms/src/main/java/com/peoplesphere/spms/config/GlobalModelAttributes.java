package com.peoplesphere.spms.config;

import com.peoplesphere.spms.security.AppUserDetails;
import com.peoplesphere.spms.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds the logged-in user and unread notification count to every view. */
@ControllerAdvice
public class GlobalModelAttributes {
    private final NotificationService notifications;

    public GlobalModelAttributes(NotificationService notifications) { this.notifications = notifications; }

    @ModelAttribute
    public void common(Model model, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AppUserDetails u) {
            model.addAttribute("me", u);
            model.addAttribute("isHr", u.isHr());
            model.addAttribute("unreadCount", notifications.unreadCount(u.getEmployeeId()));
        }
    }
}
