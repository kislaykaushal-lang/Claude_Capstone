package com.example.expense.common;

import java.util.Set;

/** The authenticated caller, loaded from the database for each request. */
public record CurrentUser(long id, String username, Set<Role> roles) {

    public CurrentUser {
        roles = Set.copyOf(roles);
    }
}
