package de.faridzaid.kreditantrag.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** OAuth2 resource server for access tokens issued by Microsoft Entra ID. */
@Configuration
@Profile("entra")
public class EntraSecurityConfig {

    /** Entra app roles (as defined in the app registration) and the application role each grants. */
    static final Map<String, Role> APP_ROLES = Map.of("Clerk", Role.CLERK, "Approver", Role.APPROVER);

    @Bean
    SecurityFilterChain entraSecurityFilterChain(HttpSecurity http, SecurityRules rules) throws Exception {
        rules.applyTo(http)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(rules.authenticationEntryPoint())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${entra.issuer}") String issuer, @Value("${entra.audience}") String audience) {
        // The signing keys are discovered from the issuer's OpenID configuration on first use.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuer).build();
        decoder.setJwtValidator(tokenValidator(issuer, audience));
        return decoder;
    }

    /** Signature is checked by the decoder; this adds expiry, issuer and audience. */
    static OAuth2TokenValidator<Jwt> tokenValidator(String issuer, String audience) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience)));
    }

    static JwtAuthenticationConverter jwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(EntraSecurityConfig::authorities);
        // Readable and unique within the tenant; "sub" would be an opaque id in createdBy.
        converter.setPrincipalClaimName("preferred_username");
        return converter;
    }

    /** Unknown roles are ignored, so a token without a known role gets no access at all. */
    static Collection<GrantedAuthority> authorities(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .map(APP_ROLES::get)
                .filter(Objects::nonNull)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList();
    }
}
