package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.AttendanceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;

/** The employee is always taken from the session, never from request parameters (ownership by design). */
@Controller
@RequestMapping("/my/attendance")
public class SelfAttendanceController {
    private final CurrentUserService currentUser;
    private final AttendanceService attendance;

    public SelfAttendanceController(CurrentUserService currentUser, AttendanceService attendance) {
        this.currentUser = currentUser; this.attendance = attendance;
    }

    @GetMapping
    public String view(@RequestParam(defaultValue = "0") int page, Model model) {
        Employee e = currentUser.employee();
        model.addAttribute("today", attendance.today(e.getId()).orElse(null));
        model.addAttribute("page", attendance.history(e.getId(), page));
        model.addAttribute("summary", attendance.monthSummary(e.getId(), YearMonth.now()));
        model.addAttribute("path", "/my/attendance");
        model.addAttribute("qs", "");
        return "employee/attendance";
    }

    @PostMapping("/check-in")
    public String checkIn(RedirectAttributes ra) {
        attendance.checkIn(currentUser.employee());
        ra.addFlashAttribute("success", "Checked in successfully.");
        return "redirect:/my/attendance";
    }

    @PostMapping("/check-out")
    public String checkOut(RedirectAttributes ra) {
        attendance.checkOut(currentUser.employee());
        ra.addFlashAttribute("success", "Checked out successfully.");
        return "redirect:/my/attendance";
    }
}
