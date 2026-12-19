package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.PasswordChangeForm;
import com.peoplesphere.spms.dto.ProfileForm;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Own profile only - there is no id parameter, so another employee's profile can never be requested. */
@Controller
@RequestMapping("/profile")
public class ProfileController {
    private final CurrentUserService currentUser;
    private final EmployeeService employees;

    public ProfileController(CurrentUserService currentUser, EmployeeService employees) {
        this.currentUser = currentUser; this.employees = employees;
    }

    @GetMapping
    public String view(Model model) {
        Employee e = currentUser.employee();
        ProfileForm f = new ProfileForm();
        f.setPhone(e.getPhone()); f.setAddress(e.getAddress());
        profileModel(model, e, f);
        return "employee/profile";
    }

    @PostMapping
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult br, Model model, RedirectAttributes ra) {
        Employee e = currentUser.employee();
        if (br.hasErrors()) {
            profileModel(model, e, form);
            return "employee/profile";
        }
        employees.updateContact(e, form);
        ra.addFlashAttribute("success", "Contact details updated.");
        return "redirect:/profile";
    }

    @GetMapping("/password")
    public String passwordForm(Model model) {
        model.addAttribute("form", new PasswordChangeForm());
        return "employee/password";
    }

    @PostMapping("/password")
    public String changePassword(@Valid @ModelAttribute("form") PasswordChangeForm form, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                employees.changePassword(currentUser.employee(), form);
                ra.addFlashAttribute("success", "Password changed successfully.");
                return "redirect:/profile";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        form.setCurrentPassword(null); form.setNewPassword(null); form.setConfirmPassword(null);
        return "employee/password";
    }

    private void profileModel(Model model, Employee e, ProfileForm f) {
        model.addAttribute("employee", e);
        model.addAttribute("form", f);
        model.addAttribute("role", currentUser.principal().getRole());
    }
}
