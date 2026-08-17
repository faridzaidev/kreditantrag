package de.faridzaid.kreditantrag.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

/** Issuer and audience checks, which the mocked decoder in {@link EntraSecurityTest} skips. */
class EntraTokenValidatorTest {

    static final String ISSUER = "https://login.microsoftonline.com/00000000-0000-0000-0000-000000000000/v2.0";
    static final String AUDIENCE = "api://kreditantrag";

    final OAuth2TokenValidator<Jwt> validator = EntraSecurityConfig.tokenValidator(ISSUER, AUDIENCE);

    @Test
    void acceptsTokenForThisApiFromTheConfiguredIssuer() {
        assertThat(validator.validate(token(ISSUER, AUDIENCE)).hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenForAnotherAudience() {
        assertThat(validator.validate(token(ISSUER, "api://other-app")).hasErrors()).isTrue();
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        assertThat(validator.validate(token("https://evil.example.org", AUDIENCE)).hasErrors()).isTrue();
    }

    private static Jwt token(String issuer, String audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
