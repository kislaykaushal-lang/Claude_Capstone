package com.example.expense.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/** Refuses to start when the H2 console is enabled outside the {@code local} profile (NFR-02). */
@Component
@Lazy(false)
class H2ConsoleGuard {

    private static final Logger log = LoggerFactory.getLogger(H2ConsoleGuard.class);

    H2ConsoleGuard(Environment environment) {
        if (environment.getProperty("spring.h2.console.enabled", Boolean.class, false)
                && !environment.acceptsProfiles(Profiles.of("local"))) {
            String reason = "The H2 console is allowed only in the local profile: "
                    + "remove spring.h2.console.enabled.";
            // Logged first, because exception messages are removed from log output.
            log.error(reason);
            throw new IllegalStateException(reason);
        }
    }
}
