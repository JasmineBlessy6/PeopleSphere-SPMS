package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.AttendanceCorrectionForm;
import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.enums.AttendanceStatus;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.AttendanceService;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.util.QueryStrings;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/hr/attendance")
@PreAuthorize("hasRole('HR')")
public class HrAttendanceController {
    private final AttendanceService attendance;
    private final DepartmentService departments;
    private final CurrentUserService currentUser;

    public HrAttendanceController(AttendanceService attendance, DepartmentService departments, CurrentUserService currentUser) {
        this.attendance = attendance; this.departments = departments; this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long departmentId,
                       @RequestParam(required = false) AttendanceStatus status, @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", attendance.search(date, q, departmentId, status, page));
        model.addAttribute("date", date); model.addAttribute("q", q);
        model.addAttribute("departmentId", departmentId); model.addAttribute("status", status);
        model.addAttribute("departments", departments.all());
        model.addAttribute("statuses", AttendanceStatus.values());
        model.addAttribute("path", "/hr/attendance");
        model.addAttribute("qs", QueryStrings.build("date", date, "q", q, "departmentId", departmentId, "status", status));
        model.addAttribute("today", LocalDate.now());
        return "hr/attendance";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Attendance a = attendance.get(id);
        model.addAttribute("record", a);
        model.addAttribute("form", AttendanceCorrectionForm.from(a));
        model.addAttribute("statuses", AttendanceStatus.values());
        return "hr/attendance-edit";
    }

    @PostMapping("/{id}")
    public String correct(@PathVariable Long id, @Valid @ModelAttribute("form") AttendanceCorrectionForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        Attendance a = attendance.get(id);
        if (!br.hasErrors()) {
            try {
                attendance.correct(id, form, currentUser.employee());
                ra.addFlashAttribute("success", "Attendance corrected and recorded in the audit log.");
                return "redirect:/hr/attendance?date=" + a.getAttendanceDate();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("record", a);
        model.addAttribute("statuses", AttendanceStatus.values());
        return "hr/attendance-edit";
    }

    @PostMapping("/generate-absences")
    public String generateAbsences(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, RedirectAttributes ra) {
        int n = attendance.generateAbsences(date, currentUser.employee());
        ra.addFlashAttribute("success", n + " employee(s) marked absent for " + date + ".");
        return "redirect:/hr/attendance?date=" + date;
    }
}
