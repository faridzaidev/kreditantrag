package de.faridzaid.kreditantrag.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SecurityProfileGuardTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(SecurityProfileGuard.class);

    @Test
    void startsWithDemoProfile() {
        runner.withPropertyValues("spring.profiles.active=demo")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void startsWithEntraProfile() {
        runner.withPropertyValues("spring.profiles.active=entra")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void refusesToStartWithoutSecurityProfile() {
        runner.run(context -> assertThat(context).getFailure()
                .hasMessageContaining("Exactly one of the profiles 'demo' or 'entra' must be active"));
    }

    @Test
    void refusesToStartWithBothSecurityProfiles() {
        runner.withPropertyValues("spring.profiles.active=demo,entra")
                .run(context -> assertThat(context).getFailure()
                        .hasMessageContaining("Exactly one of the profiles 'demo' or 'entra' must be active"));
    }
}
