package com.example.expense.audit;

import com.example.expense.common.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AuditQueryService {

    private static final Sort CHRONOLOGICAL = Sort.by("occurredAt", "id");

    private final AuditEntryRepository entries;
    private final JsonMapper jsonMapper;

    AuditQueryService(AuditEntryRepository entries, JsonMapper jsonMapper) {
        this.entries = entries;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEntryResponse> list(PageRequest page) {
        return PageResponse.of(entries.findAll(page.withSort(CHRONOLOGICAL)), this::toResponse);
    }

    private AuditEntryResponse toResponse(AuditEntry entry) {
        return new AuditEntryResponse(entry.getId(), entry.getActorId(), entry.getUsername(), entry.getActingRole(),
                entry.getAction(), entry.getOccurredAt(), entry.getRecordType(), entry.getRecordId(),
                entry.getClaimId(), toTree(entry.getOldValues()), toTree(entry.getNewValues()), entry.getComment());
    }

    private JsonNode toTree(String json) {
        return json == null ? null : jsonMapper.readTree(json);
    }
}
