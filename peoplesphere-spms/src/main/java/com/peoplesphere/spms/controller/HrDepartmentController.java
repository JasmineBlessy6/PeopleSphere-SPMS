package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.DepartmentForm;
import com.peoplesphere.spms.entity.Department;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.security.CurrentUserService;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/hr/departments")
@PreAuthorize("hasRole('HR')")
public class HrDepartmentController {
    private final DepartmentService departments;
    private final EmployeeService employees;
    private final CurrentUserService currentUser;

    public HrDepartmentController(DepartmentService departments, EmployeeService employees, CurrentUserService currentUser) {
        this.departments = departments; this.employees = employees; this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, Model model) {
        List<Department> list = departments.search(q);
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Department d : list) counts.put(d.getId(), departments.activeCount(d.getId()));
        model.addAttribute("departments", list);
        model.addAttribute("counts", counts);
        model.addAttribute("q", q);
        return "hr/departments";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        formModel(model, new DepartmentForm(), true, null);
        return "hr/department-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") DepartmentForm form, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Department d = departments.create(form, currentUser.employee());
                ra.addFlashAttribute("success", "Department '" + d.getName() + "' created.");
                return "redirect:/hr/departments";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        formModel(model, form, true, null);
        return "hr/department-form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("dept", departments.get(id));
        model.addAttribute("members", departments.members(id));
        return "hr/department-detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Department d = departments.get(id);
        formModel(model, DepartmentForm.from(d), false, d);
        return "hr/department-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DepartmentForm form, BindingResult br,
                         Model model, RedirectAttributes ra) {
        Department d = departments.get(id);
        if (!br.hasErrors()) {
            try {
                departments.update(id, form, currentUser.employee());
                ra.addFlashAttribute("success", "Department updated.");
                return "redirect:/hr/departments";
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        formModel(model, form, false, d);
        return "hr/department-form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        departments.delete(id, currentUser.employee());
        ra.addFlashAttribute("success", "Department deleted.");
        return "redirect:/hr/departments";
    }

    private void formModel(Model model, DepartmentForm form, boolean isNew, Department existing) {
        model.addAttribute("form", form);
        model.addAttribute("isNew", isNew);
        model.addAttribute("dept", existing);
        model.addAttribute("candidates", employees.activeEmployees());
    }
}
