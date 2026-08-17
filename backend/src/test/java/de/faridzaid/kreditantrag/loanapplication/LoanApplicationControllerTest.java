package de.faridzaid.kreditantrag.loanapplication;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import de.faridzaid.kreditantrag.security.CurrentUserProvider;
import de.faridzaid.kreditantrag.security.DemoSecurityConfig;
import de.faridzaid.kreditantrag.security.SecurityRules;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Request validation and the problem details format; the service is mocked. */
@WebMvcTest(LoanApplicationController.class)
@Import({DemoSecurityConfig.class, SecurityRules.class, CurrentUserProvider.class})
@ActiveProfiles("demo")
@WithMockUser(username = "clerk", roles = "CLERK")
class LoanApplicationControllerTest {

    static final String BASE = "/api/v1/loan-applications";
    static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    LoanApplicationService service;

    @Test
    void invalidCreateRequestReturnsAllFieldErrors() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "A", "amount": 999.99, "termMonths": 400}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors", hasSize(4)))
                .andExpect(jsonPath("$.errors[0].field").value("amount"))
                .andExpect(jsonPath("$.errors[1].field").value("applicantName"))
                .andExpect(jsonPath("$.errors[2].field").value("purpose"))
                .andExpect(jsonPath("$.errors[3].field").value("termMonths"));
        verifyNoInteractions(service);
    }

    @Test
    void amountWithMoreThanTwoDecimalsIsRejected() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "Max Mustermann", "amount": 5000.001, "termMonths": 12, "purpose": "OTHER"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amount"));
    }

    @Test
    void malformedJsonIsAValidationErrorWithoutInternalDetails() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"purpose\": \"YACHT\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.detail", not(containsString("Jackson"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void pageSizeAboveOneHundredIsRejected() throws Exception {
        mvc.perform(get(BASE).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("size"));
    }

    @Test
    void invalidIdIsAValidationError() throws Exception {
        mvc.perform(get(BASE + "/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    @Test
    void transitionWithoutActionAndVersionIsRejected() throws Exception {
        mvc.perform(post(BASE + "/{id}/transitions", ID).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("action"))
                .andExpect(jsonPath("$.errors[1].field").value("version"));
    }

    @Test
    void businessRuleViolationIsMappedToItsStatusAndCode() throws Exception {
        when(service.transition(eq(ID), any(), any()))
                .thenThrow(new BusinessException(ErrorCode.FOUR_EYES_VIOLATION, "The creator must not run action APPROVE."));

        mvc.perform(post(BASE + "/{id}/transitions", ID).contentType(MediaType.APPLICATION_JSON).content("""
                        {"action": "APPROVE", "version": 3}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("FOUR_EYES_VIOLATION"))
                .andExpect(jsonPath("$.detail").value("The creator must not run action APPROVE."));
    }

    @Test
    void unknownApplicationReturnsNotFound() throws Exception {
        when(service.get(eq(ID), any())).thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "Loan application not found."));

        mvc.perform(get(BASE + "/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
