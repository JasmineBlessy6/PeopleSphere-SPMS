package com.peoplesphere.spms;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Boots the whole application on in-memory H2 with demo data. Every test rolls back its changes. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class AbstractIntegrationTest {

    protected static final String DEMO_PASSWORD = "Demo@12345";

    @Autowired protected MockMvc mvc;

    /** Performs a real form login and returns the authenticated session. */
    protected MockHttpSession login(String username, String loginType) throws Exception {
        MvcResult result = mvc.perform(post("/login")
                        .param("username", username).param("password", DEMO_PASSWORD).param("loginType", loginType).with(csrf()))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected MockHttpSession loginHr(String username) throws Exception { return login(username, "HR"); }
    protected MockHttpSession loginEmployee(String username) throws Exception { return login(username, "EMPLOYEE"); }

    /** First Monday-Friday date at least {@code minDaysAhead} days from today. */
    protected static LocalDate futureWeekday(int minDaysAhead) {
        LocalDate d = LocalDate.now().plusDays(minDaysAhead);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) d = d.plusDays(1);
        return d;
    }
}
