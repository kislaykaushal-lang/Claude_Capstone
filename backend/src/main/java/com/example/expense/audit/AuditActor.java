package com.example.expense.audit;

import com.example.expense.common.Role;

/** Who made a change, and in which role. */
public record AuditActor(Long id, String username, Role role) {

    /** Changes the application makes itself, such as seeding. */
    public static final AuditActor SYSTEM = new AuditActor(null, "SYSTEM", null);
}
