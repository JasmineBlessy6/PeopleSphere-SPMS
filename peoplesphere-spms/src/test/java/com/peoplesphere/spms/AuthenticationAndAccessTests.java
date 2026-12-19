package com.peoplesphere.spms;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.Notification;
import com.peoplesphere.spms.entity.Payroll;
import com.peoplesphere.spms.repository.EmployeeRepository;
import com.peoplesphere.spms.repository.NotificationRepository;
import com.peoplesphere.spms.repository.PayrollRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthenticationAndAccessTests extends AbstractIntegrationTest {

    @Autowired EmployeeRepository employees;
    @Autowired PayrollRepository payrolls;
    @Autowired NotificationRepository notifications;

    // 1. HR login
    @Test
    void hrAccountCanSignInThroughHrLogin() throws Exception {
        mvc.perform(post("/login").param("username", "HR001").param("password", DEMO_PASSWORD).param("loginType", "HR").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/hr/dashboard"))
                .andExpect(authenticated().withRoles("HR"));
    }

    // 2. Employee login
    @Test
    void employeeAccountCanSignInThroughEmployeeLogin() throws Exception {
        mvc.perform(post("/login").param("username", "EMP001").param("password", DEMO_PASSWORD).param("loginType", "EMPLOYEE").with(csrf()))
                .andExpect(redirectedUrl("/employee/dashboard"))
                .andExpect(authenticated().withRoles("EMPLOYEE"));
    }

    @Test
    void signInWithRegisteredEmailWorks() throws Exception {
        mvc.perform(post("/login").param("username", "rahul.verma@peoplesphere.example").param("password", DEMO_PASSWORD)
                        .param("loginType", "EMPLOYEE").with(csrf()))
                .andExpect(redirectedUrl("/employee/dashboard"));
    }

    // 3. Employee rejected on HR login
    @Test
    void employeeAccountIsRejectedByHrLogin() throws Exception {
        mvc.perform(post("/login").param("username", "EMP001").param("password", DEMO_PASSWORD).param("loginType", "HR").with(csrf()))
                .andExpect(redirectedUrl("/login?error=role&type=HR"))
                .andExpect(unauthenticated());
        mvc.perform(get("/login").param("error", "role").param("type", "HR"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("loginError", "Access denied. This account is not authorized for HR Administrator access."));
    }

    @Test
    void hrAccountIsRejectedByEmployeeLoginOption() throws Exception {
        mvc.perform(post("/login").param("username", "HR001").param("password", DEMO_PASSWORD).param("loginType", "EMPLOYEE").with(csrf()))
                .andExpect(redirectedUrl("/login?error=role&type=EMPLOYEE"))
                .andExpect(unauthenticated());
    }

    @Test
    void wrongPasswordGivesGenericError() throws Exception {
        mvc.perform(post("/login").param("username", "EMP001").param("password", "wrong-password-1").param("loginType", "EMPLOYEE").with(csrf()))
                .andExpect(redirectedUrl("/login?error=invalid&type=EMPLOYEE"))
                .andExpect(unauthenticated());
        mvc.perform(post("/login").param("username", "NOBODY").param("password", "wrong-password-1").param("loginType", "EMPLOYEE").with(csrf()))
                .andExpect(redirectedUrl("/login?error=invalid&type=EMPLOYEE"));
    }

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/login").param("username", "EMP001").param("password", DEMO_PASSWORD).param("loginType", "EMPLOYEE"))
                .andExpect(status().isForbidden());
    }

    // 4. Protected dashboards
    @Test
    void protectedPagesRequireLogin() throws Exception {
        for (String url : new String[]{"/hr/dashboard", "/employee/dashboard", "/my/attendance", "/profile", "/hr/employees"}) {
            mvc.perform(get(url)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void dashboardsRenderForTheRightRole() throws Exception {
        MockHttpSession hr = loginHr("HR001");
        mvc.perform(get("/hr/dashboard").session(hr)).andExpect(status().isOk()).andExpect(view().name("hr/dashboard"))
                .andExpect(model().attributeExists("dash", "charts"));
        MockHttpSession emp = loginEmployee("EMP001");
        mvc.perform(get("/employee/dashboard").session(emp)).andExpect(status().isOk()).andExpect(view().name("employee/dashboard"));
    }

    // 5. Employee denied HR-only endpoints
    @Test
    void employeeCannotOpenHrOnlyUrls() throws Exception {
        MockHttpSession emp = loginEmployee("EMP001");
        for (String url : new String[]{"/hr/dashboard", "/hr/employees", "/hr/employees/new", "/hr/departments", "/hr/attendance",
                "/hr/leaves", "/hr/payroll", "/hr/payroll/generate", "/hr/reports", "/hr/reports/employees"}) {
            mvc.perform(get(url).session(emp)).andExpect(status().isForbidden());
        }
    }

    @Test
    void employeeCannotPerformHrActions() throws Exception {
        MockHttpSession emp = loginEmployee("EMP001");
        Employee other = employees.findByEmployeeCode("EMP002").orElseThrow();
        mvc.perform(post("/hr/employees/{id}/deactivate", other.getId()).session(emp).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/hr/leaves/1/approve").session(emp).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/hr/payroll/generate").session(emp).with(csrf()).param("period", "2026-01")).andExpect(status().isForbidden());
    }

    // 6. Ownership checks
    @Test
    void employeeCannotReadAnotherEmployeesPayslip() throws Exception {
        Employee emp1 = employees.findByEmployeeCode("EMP001").orElseThrow();
        Employee emp2 = employees.findByEmployeeCode("EMP002").orElseThrow();
        Payroll mine = payrolls.findFirstByEmployeeIdOrderByPayYearDescPayMonthDesc(emp1.getId()).orElseThrow();
        Payroll theirs = payrolls.findFirstByEmployeeIdOrderByPayYearDescPayMonthDesc(emp2.getId()).orElseThrow();
        MockHttpSession session = loginEmployee("EMP001");

        mvc.perform(get("/my/payslips/{id}", mine.getId()).session(session)).andExpect(status().isOk());
        mvc.perform(get("/my/payslips/{id}", theirs.getId()).session(session)).andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotMarkAnotherEmployeesNotificationAsRead() throws Exception {
        Employee hr = employees.findByEmployeeCode("HR001").orElseThrow();
        Notification hrNotification = notifications.findTop5ByRecipientIdOrderByCreatedAtDesc(hr.getId()).get(0);
        MockHttpSession session = loginEmployee("EMP001");
        mvc.perform(post("/notifications/{id}/read", hrNotification.getId()).session(session).with(csrf())).andExpect(status().isForbidden());
        assertThat(hrNotification.isRead()).isFalse();
    }

    @Test
    void profileUrlAlwaysShowsTheLoggedInUserOnly() throws Exception {
        MockHttpSession session = loginEmployee("EMP001");
        mvc.perform(get("/profile").param("id", "1").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("employee", org.hamcrest.Matchers.hasProperty("employeeCode", org.hamcrest.Matchers.is("EMP001"))));
    }

    // 7. HR self-service
    @Test
    void hrCanUseEmployeeSelfServicePages() throws Exception {
        MockHttpSession hr = loginHr("HR001");
        for (String url : new String[]{"/employee/dashboard", "/profile", "/profile/password", "/my/attendance", "/my/leaves",
                "/my/leaves/apply", "/my/payslips", "/notifications"}) {
            mvc.perform(get(url).session(hr)).andExpect(status().isOk());
        }
    }

    @Test
    void hrAdministrationPagesRenderWithoutErrors() throws Exception {
        MockHttpSession hr = loginHr("HR001");
        for (String url : new String[]{"/hr/employees", "/hr/employees/new", "/hr/departments", "/hr/departments/new", "/hr/attendance",
                "/hr/leaves", "/hr/payroll", "/hr/payroll/generate", "/hr/reports", "/hr/reports/employees", "/hr/reports/departments",
                "/hr/reports/attendance-daily", "/hr/reports/attendance-monthly", "/hr/reports/leave-summary",
                "/hr/reports/leave-pending", "/hr/reports/payroll"}) {
            mvc.perform(get(url).session(hr)).andExpect(status().isOk());
        }
        mvc.perform(get("/hr/reports/employees/csv").session(hr)).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("text/csv")));
    }

    @Test
    void hrCanViewEmployeeDetailAndEditForm() throws Exception {
        MockHttpSession hr = loginHr("HR001");
        Employee e = employees.findByEmployeeCode("EMP001").orElseThrow();
        mvc.perform(get("/hr/employees/{id}", e.getId()).session(hr)).andExpect(status().isOk());
        mvc.perform(get("/hr/employees/{id}/edit", e.getId()).session(hr)).andExpect(status().isOk());
    }

    // 11. Logout and session invalidation
    @Test
    void logoutInvalidatesTheSession() throws Exception {
        MockHttpSession session = loginEmployee("EMP001");
        mvc.perform(get("/employee/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/employee/dashboard").session(session)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void logoutRequiresPostAndCsrf() throws Exception {
        MockHttpSession session = loginEmployee("EMP001");
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
    }
}
