package com.example.expense.audit;

import java.util.Map;

/**
 * One change to record. The values must never contain passwords or their hashes. {@code claimId},
 * the value maps and {@code comment} are {@code null} when they do not apply.
 */
public record AuditEvent(AuditAction action, AuditRecordType recordType, long recordId, Long claimId,
        Map<String, Object> oldValues, Map<String, Object> newValues, String comment) {
}
