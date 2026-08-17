package de.faridzaid.kreditantrag.security;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Everything both security profiles share; they only differ in how a user authenticates. */
@Component
public class SecurityRules {

    private static final String LOAN_APPLICATIONS = "/api/v1/loan-applications";

    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final AccessDeniedHandler accessDeniedHandler;

    /**
     * 401 and 403 are routed through GlobalExceptionHandler so they use the same problem details as
     * every other error. The 401 deliberately has no WWW-Authenticate header, which would make
     * browsers show their own login dialog.
     */
    public SecurityRules(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.authenticationEntryPoint = (request, response, ex) -> exceptionResolver.resolveException(
                request, response, null, new BusinessException(ErrorCode.UNAUTHENTICATED, "Authentication required."));
        this.accessDeniedHandler = (request, response, ex) -> exceptionResolver.resolveException(
                request, response, null, new BusinessException(ErrorCode.ACCESS_DENIED, "Access denied."));
    }

    public HttpSecurity applyTo(HttpSecurity http, String... additionalPublicPaths) throws Exception {
        return http
                // No cookies or sessions: every request carries its credentials, so CSRF cannot be exploited.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(additionalPublicPaths).permitAll()
                        .requestMatchers(HttpMethod.POST, LOAN_APPLICATIONS).hasRole(Role.CLERK.name())
                        .requestMatchers(HttpMethod.PUT, LOAN_APPLICATIONS + "/*").hasRole(Role.CLERK.name())
                        .requestMatchers("/api/**").hasAnyRole(Role.CLERK.name(), Role.APPROVER.name())
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
    }

    /** Also needed by the login mechanisms, which report bad credentials through their own entry point. */
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return authenticationEntryPoint;
    }
}
