package com.example.expense.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The signing key comes from the environment. It is never committed. */
@ConfigurationProperties("app.security.jwt")
record JwtProperties(String signingKey, @DefaultValue("30m") Duration tokenLifetime) {

    JwtProperties {
        if (tokenLifetime.isZero() || tokenLifetime.isNegative()) {
            throw new IllegalArgumentException("app.security.jwt.token-lifetime must be positive.");
        }
    }

    /** Keeps the key out of logs and error messages. */
    @Override
    public String toString() {
        return "JwtProperties[tokenLifetime=" + tokenLifetime + "]";
    }
}
