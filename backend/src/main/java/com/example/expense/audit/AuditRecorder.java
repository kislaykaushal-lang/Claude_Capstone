package com.example.expense.audit;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** The only writer of audit entries. It runs only inside the transaction of the change it records. */
@Component
public class AuditRecorder {

    private final EntityManager entityManager;
    private final Clock clock;
    private final JsonMapper jsonMapper;

    AuditRecorder(EntityManager entityManager, Clock clock, JsonMapper jsonMapper) {
        this.entityManager = entityManager;
        this.clock = clock;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditActor actor, AuditEvent event) {
        entityManager.persist(new AuditEntry(actor, event, clock.instant().truncatedTo(ChronoUnit.MICROS),
                toJson(event.oldValues()), toJson(event.newValues())));
    }

    private String toJson(Map<String, Object> values) {
        return values == null ? null : jsonMapper.writeValueAsString(values);
    }
}
