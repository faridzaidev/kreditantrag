package de.faridzaid.kreditantrag.security;

import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.faridzaid.kreditantrag.loanapplication.LoanApplicationController;
import de.faridzaid.kreditantrag.loanapplication.LoanApplicationService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Runs the real entra filter chain with a mocked {@link JwtDecoder}: the token string in the request
 * selects which claims the decoder returns. No live Entra tenant is involved.
 */
@WebMvcTest({LoanApplicationController.class, MeController.class})
@Import({EntraSecurityConfig.class, SecurityRules.class, CurrentUserProvider.class})
@ActiveProfiles("entra")
class EntraSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    LoanApplicationService service;

    @BeforeEach
    void setUp() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> switch (invocation.getArgument(0, String.class)) {
            case "clerk-token" -> jwt("erika.clerk@example.org", List.of("Clerk"));
            case "approver-token" -> jwt("anna.approver@example.org", List.of("Approver"));
            case "both-token" -> jwt("max.manager@example.org", List.of("Approver", "Clerk"));
            case "unknown-role-token" -> jwt("eve@example.org", List.of("Admin"));
            default -> throw new BadJwtException("invalid token");
        });
    }

    @Test
    void entraRolesAreMappedToApplicationRoles() throws Exception {
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer both-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("max.manager@example.org"))
                .andExpect(jsonPath("$.roles", contains("CLERK", "APPROVER")));
    }

    @Test
    void clerkRoleAllowsReading() throws Exception {
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer clerk-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", contains("CLERK")));
    }

    @Test
    void approverTokenCannotCreateApplications() throws Exception {
        mvc.perform(post("/api/v1/loan-applications").header(HttpHeaders.AUTHORIZATION, "Bearer approver-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void tokenWithoutKnownRoleIsDenied() throws Exception {
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer unknown-role-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void invalidTokenIsUnauthenticated() throws Exception {
        mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer forged-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void demoUsersAreNotAvailable() throws Exception {
        mvc.perform(get("/api/v1/me").with(httpBasic("clerk", "demo")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    private static Jwt jwt(String username, List<String> roles) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("preferred_username", username)
                .claim("roles", roles)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
