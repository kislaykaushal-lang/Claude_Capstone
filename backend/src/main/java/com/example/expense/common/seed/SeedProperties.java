package com.example.expense.common.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Passwords for seed accounts, supplied by the environment. {@code password} is used by the development
 * users; {@code admin} is the bootstrap Admin of every other profile.
 */
@ConfigurationProperties("app.seed")
record SeedProperties(String password, @DefaultValue Admin admin) {

    record Admin(String username, String password) {

        @Override
        public String toString() {
            return "Admin[username=" + username + "]";
        }
    }

    @Override
    public String toString() {
        return "SeedProperties[admin=" + admin + "]";
    }
}
