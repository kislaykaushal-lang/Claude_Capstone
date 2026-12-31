package com.example.expense.common;

/** Application roles. Kept in {@code common} so that feature packages do not depend on each other for them. */
public enum Role {
    EMPLOYEE,
    MANAGER,
    FINANCE,
    ADMIN,
    AUDITOR
}
