package com.example.expense.audit;

import com.example.expense.common.Role;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record AuditEntryResponse(long id, Long actorId, String username, Role actingRole, AuditAction action,
        Instant occurredAt, AuditRecordType recordType, long recordId, Long claimId, JsonNode oldValues,
        JsonNode newValues, String comment) {
}
