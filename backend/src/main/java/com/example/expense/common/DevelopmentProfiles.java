package com.example.expense.common;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** The profiles in which development conveniences, such as seed users, are allowed. */
public final class DevelopmentProfiles {

    private static final Profiles LOCAL_OR_TEST = Profiles.of("local", "test");

    private DevelopmentProfiles() {
    }

    public static boolean isActive(Environment environment) {
        return environment.acceptsProfiles(LOCAL_OR_TEST);
    }
}
