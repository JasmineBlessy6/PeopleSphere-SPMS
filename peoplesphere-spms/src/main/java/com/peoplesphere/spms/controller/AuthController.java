package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.security.AppUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@Controller
public class AuthController {

    @GetMapping({"/", "/dashboard"})
    public String home(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails u) {
            return u.isHr() ? "redirect:/hr/dashboard" : "redirect:/employee/dashboard";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error, @RequestParam(required = false) String type,
                        @RequestParam(required = false) String logout, Authentication auth, Model model) {
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails) return "redirect:/dashboard";
        String loginType = "HR".equalsIgnoreCase(type) ? "HR" : "EMPLOYEE";
        model.addAttribute("loginType", loginType);
        if (error != null) {
            String msg = switch (error) {
                case "role" -> loginType.equals("HR")
                        ? "Access denied. This account is not authorized for HR Administrator access."
                        : "Access denied. This account must sign in through HR Administrator Login.";
                case "inactive" -> "This account is inactive. Please contact the HR department.";
                default -> "Invalid Employee ID/email or password.";
            };
            model.addAttribute("loginError", msg);
        }
        if (logout != null) model.addAttribute("loggedOut", true);
        return "auth/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPassword() { return "auth/forgot-password"; }

    @GetMapping("/access-denied")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accessDenied() { return "error/403"; }
}
