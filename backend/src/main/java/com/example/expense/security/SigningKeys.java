package com.example.expense.security;

import com.example.expense.common.DevelopmentProfiles;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;

/** Chooses the HS256 signing key, refusing to start without a usable one. */
final class SigningKeys {

    private static final Logger log = LoggerFactory.getLogger(SigningKeys.class);
    private static final String ALGORITHM = "HmacSHA256";
    private static final int MIN_BYTES = 32;

    private SigningKeys() {
    }

    static SecretKey resolve(String configured, Environment environment) {
        if (configured == null || configured.isBlank()) {
            if (!DevelopmentProfiles.isActive(environment)) {
                throw refuse("No token signing key: set APP_JWT_SIGNING_KEY to at least 32 bytes.");
            }
            // Development only: a fresh key per start, so tokens do not survive a restart.
            byte[] generated = new byte[MIN_BYTES];
            new SecureRandom().nextBytes(generated);
            return new SecretKeySpec(generated, ALGORITHM);
        }
        byte[] bytes = configured.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_BYTES) {
            throw refuse("The token signing key is too short: HS256 needs at least 32 bytes.");
        }
        return new SecretKeySpec(bytes, ALGORITHM);
    }

    /** Logs the reason first, because exception messages are removed from log output. */
    private static IllegalStateException refuse(String reason) {
        log.error(reason);
        return new IllegalStateException(reason);
    }
}
