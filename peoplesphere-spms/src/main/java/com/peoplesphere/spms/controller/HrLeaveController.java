package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.enums.LeaveType;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.service.LeaveService;
import com.peoplesphere.spms.util.QueryStrings;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/hr/leaves")
@PreAuthorize("hasRole('HR')")
public class HrLeaveController {
    private final LeaveService leaves;
    private final DepartmentService departments;
    private final CurrentUserService currentUser;

    public HrLeaveController(LeaveService leaves, DepartmentService departments, CurrentUserService currentUser) {
        this.leaves = leaves; this.departments = departments; this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(required = false) LeaveStatus status, @RequestParam(required = false) LeaveType type,
                       @RequestParam(defaultValue = "") String q, @RequestParam(required = false) Long departmentId,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", leaves.search(q, departmentId, status, type, page));
        model.addAttribute("status", status); model.addAttribute("type", type); model.addAttribute("q", q);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("departments", departments.all());
        model.addAttribute("statuses", LeaveStatus.values());
        model.addAttribute("types", LeaveType.values());
        model.addAttribute("meEmployeeId", currentUser.principal().getEmployeeId());
        model.addAttribute("path", "/hr/leaves");
        model.addAttribute("qs", QueryStrings.build("status", status, "type", type, "q", q, "departmentId", departmentId));
        return "hr/leaves";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, @RequestParam(defaultValue = "") String comment, RedirectAttributes ra) {
        leaves.review(id, currentUser.employee(), true, comment);
        ra.addFlashAttribute("success", "Leave request approved.");
        return "redirect:/hr/leaves";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam(defaultValue = "") String comment, RedirectAttributes ra) {
        leaves.review(id, currentUser.employee(), false, comment);
        ra.addFlashAttribute("success", "Leave request rejected.");
        return "redirect:/hr/leaves";
    }
}
