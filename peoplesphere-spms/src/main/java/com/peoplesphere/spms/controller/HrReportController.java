package com.peoplesphere.spms.controller;

import com.peoplesphere.spms.dto.ReportFilter;
import com.peoplesphere.spms.enums.ReportType;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.service.DepartmentService;
import com.peoplesphere.spms.service.ReportService;
import com.peoplesphere.spms.util.QueryStrings;
import com.peoplesphere.spms.util.ReportTable;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequestMapping("/hr/reports")
@PreAuthorize("hasRole('HR')")
public class HrReportController {
    private static final int PAGE_SIZE = 15;
    private final ReportService reports;
    private final DepartmentService departments;

    public HrReportController(ReportService reports, DepartmentService departments) {
        this.reports = reports; this.departments = departments;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("types", ReportType.values());
        return "hr/reports";
    }

    @GetMapping("/{slug}")
    public String view(@PathVariable String slug, @ModelAttribute("filter") ReportFilter filter,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        ReportType type = resolve(slug);
        try {
            ReportTable table = reports.build(type, filter);
            int pages = Math.max(1, (int) Math.ceil(table.getTotal() / (double) PAGE_SIZE));
            int p = Math.min(Math.max(page, 0), pages - 1);
            model.addAttribute("table", table);
            model.addAttribute("rows", table.page(p, PAGE_SIZE));
            model.addAttribute("pageNo", p);
            model.addAttribute("totalPages", pages);
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("rows", java.util.List.of());
            model.addAttribute("pageNo", 0);
            model.addAttribute("totalPages", 1);
        }
        model.addAttribute("type", type);
        model.addAttribute("slug", slug);
        model.addAttribute("departments", departments.all());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("path", "/hr/reports/" + slug);
        model.addAttribute("qs", QueryStrings.build("q", filter.getQ(), "departmentId", filter.getDepartmentId(), "status", filter.getStatus(),
                "date", filter.getDate(), "month", filter.getMonth(), "from", filter.getFrom(), "to", filter.getTo()));
        return "hr/report";
    }

    @GetMapping("/{slug}/csv")
    public void csv(@PathVariable String slug, @ModelAttribute("filter") ReportFilter filter, HttpServletResponse response) throws IOException {
        ReportType type = resolve(slug);
        ReportTable table = reports.build(type, filter);
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + slug + "-" + LocalDate.now() + ".csv\"");
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(("\uFEFF" + table.toCsv()).getBytes(StandardCharsets.UTF_8));
    }

    private ReportType resolve(String slug) {
        ReportType t = ReportType.fromSlug(slug);
        if (t == null) throw new ResourceNotFoundException("Unknown report");
        return t;
    }
}
