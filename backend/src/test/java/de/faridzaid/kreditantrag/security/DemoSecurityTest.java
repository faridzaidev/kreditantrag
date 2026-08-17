package de.faridzaid.kreditantrag.security;

import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.faridzaid.kreditantrag.loanapplication.LoanApplicationController;
import de.faridzaid.kreditantrag.loanapplication.LoanApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({LoanApplicationController.class, MeController.class})
@Import({DemoSecurityConfig.class, SecurityRules.class, CurrentUserProvider.class})
@ActiveProfiles("demo")
class DemoSecurityTest {

    static final String BASE = "/api/v1/loan-applications";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    LoanApplicationService service;

    @Test
    void requestWithoutCredentialsGetsProblemDetailsWithoutBrowserLoginPrompt() throws Exception {
        mvc.perform(get(BASE))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void wrongPasswordGetsTheSameResponse() throws Exception {
        mvc.perform(get("/api/v1/me").with(httpBasic("clerk", "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void meReturnsUsernameAndRoles() throws Exception {
        mvc.perform(get("/api/v1/me").with(httpBasic("manager", "demo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("manager"))
                .andExpect(jsonPath("$.roles", contains("CLERK", "APPROVER")));
    }

    @Test
    void approverCannotCreateApplications() throws Exception {
        mvc.perform(post(BASE).with(httpBasic("approver", "demo")).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "Max Mustermann", "amount": 15000, "termMonths": 36, "purpose": "VEHICLE"}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        verifyNoInteractions(service);
    }

    @Test
    void approverCannotEditApplications() throws Exception {
        mvc.perform(put(BASE + "/00000000-0000-0000-0000-000000000001").with(httpBasic("approver", "demo"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void unknownPathsAreDeniedByDefault() throws Exception {
        mvc.perform(get("/internal/anything").with(httpBasic("manager", "demo")))
                .andExpect(status().isForbidden());
    }
}
