package de.faridzaid.kreditantrag;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class KreditantragApplication {

    public static void main(String[] args) {
        SpringApplication.run(KreditantragApplication.class, args);
    }

    /** Injected instead of calling Instant.now(), so tests can control time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
