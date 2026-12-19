package com.peoplesphere.spms;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.entity.LeaveBalance;
import com.peoplesphere.spms.entity.LeaveRequest;
import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.enums.LeaveType;
import com.peoplesphere.spms.repository.EmployeeRepository;
import com.peoplesphere.spms.repository.LeaveBalanceRepository;
import com.peoplesphere.spms.repository.LeaveRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LeaveWorkflowTests extends AbstractIntegrationTest {

    @Autowired EmployeeRepository employees;
    @Autowired LeaveRequestRepository leaveRequests;
    @Autowired LeaveBalanceRepository balances;

    private MockHttpServletRequestBuilder apply(MockHttpSession s, LeaveType type, LocalDate from, LocalDate to) {
        return post("/my/leaves/apply").session(s).with(csrf())
                .param("leaveType", type.name()).param("startDate", from.toString()).param("endDate", to.toString()).param("reason", "Personal work");
    }

    private LeaveBalance balance(String code, LeaveType type, int year) {
        Employee e = employees.findByEmployeeCode(code).orElseThrow();
        return balances.findByEmployeeIdAndLeaveTypeAndBalanceYear(e.getId(), type, year).orElseThrow();
    }

    private LeaveRequest firstPending(String code) {
        Employee e = employees.findByEmployeeCode(code).orElseThrow();
        return leaveRequests.findByEmployeeIdAndStatusOrderByStartDateAsc(e.getId(), LeaveStatus.PENDING).get(0);
    }

    // 8. Prevention of self-approval
    @Test
    void hrCannotApproveOrRejectOwnLeaveButAnotherHrCan() throws Exception {
        LocalDate day = futureWeekday(21);
        MockHttpSession hr1 = loginHr("HR001");
        mvc.perform(apply(hr1, LeaveType.CASUAL, day, day)).andExpect(redirectedUrl("/my/leaves"));
        LeaveRequest request = firstPending("HR001");

        mvc.perform(post("/hr/leaves/{id}/approve", request.getId()).session(hr1).with(csrf()).header("Referer", "http://localhost/hr/leaves"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("error"));
        mvc.perform(post("/hr/leaves/{id}/reject", request.getId()).session(hr1).with(csrf()).param("comment", "no")
                        .header("Referer", "http://localhost/hr/leaves"))
                .andExpect(flash().attributeExists("error"));
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.PENDING);

        MockHttpSession hr2 = loginHr("HR002");
        mvc.perform(post("/hr/leaves/{id}/approve", request.getId()).session(hr2).with(csrf()).param("comment", "OK"))
                .andExpect(flash().attributeExists("success"));
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(request.getReviewedBy().getEmployeeCode()).isEqualTo("HR002");
        assertThat(request.getReviewedAt()).isNotNull();
    }

    @Test
    void employeeCannotApproveAnything() throws Exception {
        LocalDate day = futureWeekday(25);
        MockHttpSession emp = loginEmployee("EMP002");
        mvc.perform(apply(emp, LeaveType.CASUAL, day, day));
        LeaveRequest request = firstPending("EMP002");
        mvc.perform(post("/hr/leaves/{id}/approve", request.getId()).session(emp).with(csrf())).andExpect(status().isForbidden());
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.PENDING);
    }

    // 9. Leave validation and balance consistency
    @Test
    void endDateBeforeStartDateIsRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP002");
        LocalDate start = futureWeekday(22);
        mvc.perform(apply(emp, LeaveType.CASUAL, start, start.minusDays(1)))
                .andExpect(status().isOk()).andExpect(view().name("employee/leave-apply")).andExpect(model().attributeExists("error"));
    }

    @Test
    void startDateInThePastIsRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP002");
        mvc.perform(apply(emp, LeaveType.CASUAL, LocalDate.now().minusDays(3), LocalDate.now().minusDays(3)))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
    }

    @Test
    void overlappingRequestIsRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP002");
        LocalDate day = futureWeekday(23);
        mvc.perform(apply(emp, LeaveType.CASUAL, day, day)).andExpect(redirectedUrl("/my/leaves"));
        mvc.perform(apply(emp, LeaveType.SICK, day, day)).andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        assertThat(leaveRequests.findByEmployeeIdAndStatusOrderByStartDateAsc(
                employees.findByEmployeeCode("EMP002").orElseThrow().getId(), LeaveStatus.PENDING)).hasSize(1);
    }

    @Test
    void requestLargerThanBalanceIsRejected() throws Exception {
        MockHttpSession emp = loginEmployee("EMP002");
        LocalDate start = futureWeekday(30);
        mvc.perform(apply(emp, LeaveType.CASUAL, start, start.plusDays(20)))   // ~15 working days > 12 casual days
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
    }

    @Test
    void balanceIsReservedApprovedAndRestoredConsistently() throws Exception {
        LocalDate day = futureWeekday(40);
        int year = day.getYear();
        MockHttpSession emp = loginEmployee("EMP002");
        int total = balance("EMP002", LeaveType.CASUAL, year).getTotalDays();

        mvc.perform(apply(emp, LeaveType.CASUAL, day, day)).andExpect(redirectedUrl("/my/leaves"));
        LeaveBalance b = balance("EMP002", LeaveType.CASUAL, year);
        assertThat(b.getPendingDays()).isEqualTo(1);
        assertThat(b.getAvailableDays()).isEqualTo(total - 1);

        LeaveRequest request = firstPending("EMP002");
        MockHttpSession hr = loginHr("HR001");
        mvc.perform(post("/hr/leaves/{id}/approve", request.getId()).session(hr).with(csrf()));
        mvc.perform(post("/hr/leaves/{id}/approve", request.getId()).session(hr).with(csrf()).header("Referer", "http://localhost/hr/leaves"))
                .andExpect(flash().attributeExists("error"));              // second approval must not deduct twice
        b = balance("EMP002", LeaveType.CASUAL, year);
        assertThat(b.getPendingDays()).isZero();
        assertThat(b.getUsedDays()).isEqualTo(1);
        assertThat(b.getAvailableDays()).isEqualTo(total - 1);

        mvc.perform(post("/my/leaves/{id}/cancel", request.getId()).session(emp).with(csrf())).andExpect(redirectedUrl("/my/leaves"));
        b = balance("EMP002", LeaveType.CASUAL, year);
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.CANCELLED);
        assertThat(b.getUsedDays()).isZero();
        assertThat(b.getAvailableDays()).isEqualTo(total);
    }

    @Test
    void cancellingPendingRequestReleasesReservedDays() throws Exception {
        LocalDate day = futureWeekday(45);
        MockHttpSession emp = loginEmployee("EMP002");
        mvc.perform(apply(emp, LeaveType.SICK, day, day));
        LeaveRequest request = firstPending("EMP002");
        assertThat(balance("EMP002", LeaveType.SICK, day.getYear()).getPendingDays()).isEqualTo(1);
        mvc.perform(post("/my/leaves/{id}/cancel", request.getId()).session(emp).with(csrf()));
        assertThat(balance("EMP002", LeaveType.SICK, day.getYear()).getPendingDays()).isZero();
    }

    @Test
    void rejectionRequiresACommentAndReleasesBalance() throws Exception {
        LocalDate day = futureWeekday(50);
        MockHttpSession emp = loginEmployee("EMP002");
        mvc.perform(apply(emp, LeaveType.EARNED, day, day));
        LeaveRequest request = firstPending("EMP002");
        MockHttpSession hr = loginHr("HR001");
        mvc.perform(post("/hr/leaves/{id}/reject", request.getId()).session(hr).with(csrf()).header("Referer", "http://localhost/hr/leaves"))
                .andExpect(flash().attributeExists("error"));
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.PENDING);
        mvc.perform(post("/hr/leaves/{id}/reject", request.getId()).session(hr).with(csrf()).param("comment", "Team is short-staffed"))
                .andExpect(flash().attributeExists("success"));
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.REJECTED);
        assertThat(balance("EMP002", LeaveType.EARNED, day.getYear()).getPendingDays()).isZero();
    }

    @Test
    void employeeCannotCancelAnotherEmployeesRequest() throws Exception {
        LocalDate day = futureWeekday(55);
        MockHttpSession owner = loginEmployee("EMP002");
        mvc.perform(apply(owner, LeaveType.CASUAL, day, day));
        LeaveRequest request = firstPending("EMP002");
        MockHttpSession intruder = loginEmployee("EMP003");
        mvc.perform(post("/my/leaves/{id}/cancel", request.getId()).session(intruder).with(csrf())).andExpect(status().isForbidden());
        assertThat(request.getStatus()).isEqualTo(LeaveStatus.PENDING);
    }
}
