package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.LeaveApplyForm;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.LeaveType;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.LeaveService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/my/leaves")
public class SelfLeaveController {
    private final CurrentUserService currentUser;
    private final LeaveService leaves;

    public SelfLeaveController(CurrentUserService currentUser, LeaveService leaves) {
        this.currentUser = currentUser; this.leaves = leaves;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        Employee e = currentUser.employee();
        model.addAttribute("page", leaves.mine(e.getId(), page));
        model.addAttribute("balances", leaves.ensureBalances(e, LocalDate.now().getYear()));
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("path", "/my/leaves");
        model.addAttribute("qs", "");
        return "employee/leaves";
    }

    @GetMapping("/apply")
    public String applyForm(Model model) {
        applyModel(model, new LeaveApplyForm());
        return "employee/leave-apply";
    }

    @PostMapping("/apply")
    public String apply(@Valid @ModelAttribute("form") LeaveApplyForm form, BindingResult br, Model model, RedirectAttributes ra) {
        Employee e = currentUser.employee();
        if (!br.hasErrors()) {
            try {
                leaves.apply(e, form);
                ra.addFlashAttribute("success", "Leave request submitted for approval.");
                return "redirect:/my/leaves";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        applyModel(model, form);
        return "employee/leave-apply";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        leaves.cancel(id, currentUser.employee());
        ra.addFlashAttribute("success", "Leave request cancelled.");
        return "redirect:/my/leaves";
    }

    private void applyModel(Model model, LeaveApplyForm form) {
        Employee e = currentUser.employee();
        model.addAttribute("form", form);
        model.addAttribute("types", LeaveType.values());
        model.addAttribute("balances", leaves.ensureBalances(e, LocalDate.now().getYear()));
        model.addAttribute("minDate", LocalDate.now());
    }
}
