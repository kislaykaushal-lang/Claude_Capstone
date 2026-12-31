package com.example.expense.audit;

import com.example.expense.common.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** An append-only record of one change (NFR-04). There are no setters and Hibernate never updates it. */
@Entity
@Immutable
@Table(name = "audit_entries")
public class AuditEntry {

    private static final int VALUES_LENGTH = 16_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long actorId;

    @Column(nullable = false, updatable = false, length = 50)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false, length = 20)
    private Role actingRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 50)
    private AuditAction action;

    /** UTC instant. */
    @Column(nullable = false, updatable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private AuditRecordType recordType;

    @Column(nullable = false, updatable = false)
    private long recordId;

    @Column(updatable = false)
    private Long claimId;

    /** JSON object, or {@code null}. */
    @Column(updatable = false, length = VALUES_LENGTH)
    private String oldValues;

    /** JSON object, or {@code null}. */
    @Column(updatable = false, length = VALUES_LENGTH)
    private String newValues;

    @Column(name = "comment_text", updatable = false, length = 1000)
    private String comment;

    protected AuditEntry() {
    }

    AuditEntry(AuditActor actor, AuditEvent event, Instant occurredAt, String oldValues, String newValues) {
        this.actorId = actor.id();
        this.username = actor.username();
        this.actingRole = actor.role();
        this.action = event.action();
        this.occurredAt = occurredAt;
        this.recordType = event.recordType();
        this.recordId = event.recordId();
        this.claimId = event.claimId();
        this.oldValues = oldValues;
        this.newValues = newValues;
        this.comment = event.comment();
    }

    public Long getId() {
        return id;
    }

    public Long getActorId() {
        return actorId;
    }

    public String getUsername() {
        return username;
    }

    public Role getActingRole() {
        return actingRole;
    }

    public AuditAction getAction() {
        return action;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public AuditRecordType getRecordType() {
        return recordType;
    }

    public long getRecordId() {
        return recordId;
    }

    public Long getClaimId() {
        return claimId;
    }

    public String getOldValues() {
        return oldValues;
    }

    public String getNewValues() {
        return newValues;
    }

    public String getComment() {
        return comment;
    }
}
