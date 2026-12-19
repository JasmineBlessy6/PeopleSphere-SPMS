package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('HR')")
public class HrDashboardController {
    private final DashboardService dashboard;

    public HrDashboardController(DashboardService dashboard) { this.dashboard = dashboard; }

    @GetMapping("/hr/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("dash", dashboard.hrSummary());
        model.addAttribute("charts", dashboard.hrCharts());
        return "hr/dashboard";
    }
}
