package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifications")
public class NotificationController {
    private final CurrentUserService currentUser;
    private final NotificationService notifications;

    public NotificationController(CurrentUserService currentUser, NotificationService notifications) {
        this.currentUser = currentUser; this.notifications = notifications;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", notifications.page(currentUser.principal().getEmployeeId(), page));
        model.addAttribute("path", "/notifications");
        model.addAttribute("qs", "");
        return "employee/notifications";
    }

    @PostMapping("/{id}/read")
    public String markRead(@PathVariable Long id, @RequestParam(required = false) String next, RedirectAttributes ra) {
        var n = notifications.markRead(id, currentUser.principal().getEmployeeId());
        String link = n.getLink();
        if (link != null && link.startsWith("/") && !link.startsWith("//") && "open".equals(next)) return "redirect:" + link;
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAll(RedirectAttributes ra) {
        notifications.markAllRead(currentUser.principal().getEmployeeId());
        ra.addFlashAttribute("success", "All notifications marked as read.");
        return "redirect:/notifications";
    }
}
