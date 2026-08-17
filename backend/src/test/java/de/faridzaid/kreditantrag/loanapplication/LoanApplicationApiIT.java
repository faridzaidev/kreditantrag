package de.faridzaid.kreditantrag.loanapplication;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import de.faridzaid.kreditantrag.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@IntegrationTest
class LoanApplicationApiIT {

    static final String BASE = "/api/v1/loan-applications";
    static final RequestPostProcessor CLERK = httpBasic("clerk", "demo");
    static final RequestPostProcessor APPROVER = httpBasic("approver", "demo");
    static final RequestPostProcessor MANAGER = httpBasic("manager", "demo");

    @Autowired
    MockMvc mvc;

    @Test
    void applicationGoesFromDraftToApprovedWithFullHistory() throws Exception {
        String id = create(CLERK, "Max Mustermann", "250000.00");

        mvc.perform(put(BASE + "/{id}", id).with(CLERK).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "Max Mustermann", "amount": 240000.00, "termMonths": 240,
                         "purpose": "REAL_ESTATE", "version": 0}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(240000.00))
                .andExpect(jsonPath("$.version").value(1));

        transition(id, CLERK, "SUBMIT", null, 1).andExpect(jsonPath("$.status").value("SUBMITTED"));
        transition(id, APPROVER, "START_REVIEW", null, 2).andExpect(jsonPath("$.status").value("IN_REVIEW"));
        transition(id, APPROVER, "APPROVE", "Sicherheiten ausreichend", 3)
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.version").value(4));

        mvc.perform(get(BASE + "/{id}/history", id).with(CLERK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].fromStatus").doesNotExist())
                .andExpect(jsonPath("$[0].toStatus").value("DRAFT"))
                .andExpect(jsonPath("$[1].toStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$[2].toStatus").value("IN_REVIEW"))
                .andExpect(jsonPath("$[3].fromStatus").value("IN_REVIEW"))
                .andExpect(jsonPath("$[3].toStatus").value("APPROVED"))
                .andExpect(jsonPath("$[3].changedBy").value("approver"))
                .andExpect(jsonPath("$[3].comment").value("Sicherheiten ausreichend"));
    }

    @Test
    void createReturnsLocationAndNumberFromSequence() throws Exception {
        var result = mvc.perform(post(BASE).with(CLERK).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "Erika Beispiel", "amount": 12000.50, "termMonths": 24, "purpose": "VEHICLE"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationNumber", matchesPattern("KA-\\d{4}-\\d{6}")))
                .andExpect(jsonPath("$.createdBy").value("clerk"))
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();
        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

        mvc.perform(get(result.getResponse().getHeader("Location")).with(APPROVER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.amount").value(12000.50));
    }

    @Test
    void listFiltersByStatusAndPagesNewestFirst() throws Exception {
        String first = create(CLERK, "Antragsteller Eins", "10000.00");
        create(CLERK, "Antragsteller Zwei", "20000.00");
        String third = create(CLERK, "Antragsteller Drei", "30000.00");
        transition(first, CLERK, "SUBMIT", null, 0);
        transition(third, CLERK, "SUBMIT", null, 0);

        mvc.perform(get(BASE).with(APPROVER).param("status", "SUBMITTED").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(third));

        mvc.perform(get(BASE).with(APPROVER).param("status", "SUBMITTED").param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content[0].id").value(first));

        mvc.perform(get(BASE).with(APPROVER))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void managerCannotApproveOwnApplication() throws Exception {
        String id = create(MANAGER, "Max Mustermann", "50000.00");
        transition(id, MANAGER, "SUBMIT", null, 0);

        mvc.perform(get(BASE + "/{id}", id).with(MANAGER))
                .andExpect(jsonPath("$.allowedActions", hasSize(0)));
        mvc.perform(post(BASE + "/{id}/transitions", id).with(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "START_REVIEW", "version": 1}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FOUR_EYES_VIOLATION"));

        transition(id, APPROVER, "START_REVIEW", null, 1);
        mvc.perform(post(BASE + "/{id}/transitions", id).with(MANAGER).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "APPROVE", "version": 2}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FOUR_EYES_VIOLATION"));
    }

    @Test
    void responseContainsAllowedActionsForTheCurrentUser() throws Exception {
        String id = create(CLERK, "Max Mustermann", "15000.00");

        mvc.perform(get(BASE + "/{id}", id).with(CLERK))
                .andExpect(jsonPath("$.allowedActions[0]").value("SUBMIT"))
                .andExpect(jsonPath("$.editable").value(true));
        mvc.perform(get(BASE + "/{id}", id).with(APPROVER))
                .andExpect(jsonPath("$.allowedActions", hasSize(0)))
                .andExpect(jsonPath("$.editable").value(false));
    }

    @Test
    void missingRejectCommentWinsOverUnknownId() throws Exception {
        mvc.perform(post(BASE + "/{id}/transitions", "00000000-0000-0000-0000-000000000000").with(APPROVER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "REJECT", "comment": " ", "version": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMENT_REQUIRED"));
    }

    @Test
    void staleVersionIsRefused() throws Exception {
        String id = create(CLERK, "Max Mustermann", "15000.00");
        transition(id, CLERK, "SUBMIT", null, 0);

        mvc.perform(post(BASE + "/{id}/transitions", id).with(APPROVER).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "START_REVIEW", "version": 0}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }

    @Test
    void submittedApplicationCannotBeEdited() throws Exception {
        String id = create(CLERK, "Max Mustermann", "15000.00");
        transition(id, CLERK, "SUBMIT", null, 0);

        mvc.perform(put(BASE + "/{id}", id).with(CLERK).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "Max Mustermann", "amount": 16000.00, "termMonths": 36,
                         "purpose": "VEHICLE", "version": 1}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_EDITABLE"));
    }

    private String create(RequestPostProcessor user, String applicantName, String amount) throws Exception {
        var result = mvc.perform(post(BASE).with(user).contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicantName": "%s", "amount": %s, "termMonths": 60, "purpose": "REAL_ESTATE"}
                        """.formatted(applicantName, amount)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private ResultActions transition(String id, RequestPostProcessor user,
                                     String action, String comment, long version)
            throws Exception {
        String commentJson = comment == null ? "null" : "\"" + comment + "\"";
        return mvc.perform(post(BASE + "/{id}/transitions", id).with(user).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action": "%s", "comment": %s, "version": %d}
                                """.formatted(action, commentJson, version)))
                .andExpect(status().isOk());
    }
}
