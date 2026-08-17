package de.faridzaid.kreditantrag.security;

import java.util.Arrays;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start unless exactly one of the profiles "demo" and "entra" is active. Without this,
 * a missing profile would silently fall back to Spring Boot's default security. Implemented as a
 * {@link BeanFactoryPostProcessor} so it runs before any other bean is created and its message is
 * the first error, not a follow-up one.
 */
@Component
public class SecurityProfileGuard implements BeanFactoryPostProcessor, EnvironmentAware {

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        boolean demo = environment.matchesProfiles("demo");
        boolean entra = environment.matchesProfiles("entra");
        if (demo == entra) {
            throw new IllegalStateException(
                    "Exactly one of the profiles 'demo' or 'entra' must be active, but active profiles are "
                            + Arrays.toString(environment.getActiveProfiles()));
        }
    }
}
