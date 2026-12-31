package com.example.expense.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.example.expense.common.Role;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.repository.CrudRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@Tag("FR-14")
@Tag("NFR-04")
@SpringBootTest
@ActiveProfiles("test")
class AuditRecorderTest {

    /** Record ids far from any real one, so that each test finds only its own entries. */
    private static final AtomicLong RECORD_IDS = new AtomicLong(1_000_000);
    private static final AuditActor ACTOR = new AuditActor(42L, "recorder-test", Role.ADMIN);

    @Autowired
    private AuditRecorder recorder;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;

    private final long recordId = RECORD_IDS.incrementAndGet();

    @Test
    void anEntryHoldsEverythingAboutTheChange() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        record();

        AuditEntry entry = onlyEntry();
        assertThat(entry.getActorId()).isEqualTo(42L);
        assertThat(entry.getUsername()).isEqualTo("recorder-test");
        assertThat(entry.getActingRole()).isEqualTo(Role.ADMIN);
        assertThat(entry.getAction()).isEqualTo(AuditAction.USER_CREATED);
        assertThat(entry.getRecordType()).isEqualTo(AuditRecordType.USER);
        assertThat(entry.getClaimId()).isEqualTo(7L);
        assertThat(entry.getOccurredAt()).isBetween(before, Instant.now().plusSeconds(1));
        assertThat(entry.getOldValues()).isEqualTo("{\"department\":\"Old\"}");
        assertThat(entry.getNewValues()).isEqualTo("{\"department\":\"New\"}");
        assertThat(entry.getComment()).isEqualTo("moved");
    }

    @Test
    void recordingOutsideATransactionFails() {
        assertThatExceptionOfType(IllegalTransactionStateException.class)
                .isThrownBy(() -> recorder.record(ACTOR, event()));

        assertThat(count()).isZero();
    }

    @Test
    @Tag("NFR-03")
    void anEntryIsRolledBackWithTheChange() {
        transaction.executeWithoutResult(status -> {
            recorder.record(ACTOR, event());
            status.setRollbackOnly();
        });

        assertThat(count()).isZero();
    }

    @Test
    @Tag("US-13.AC2")
    void theRepositoryOffersNoWayToChangeOrDelete() {
        assertThat(AuditEntryRepository.class.getMethods())
                .isNotEmpty()
                .allSatisfy(method -> assertThat(method.getName()).startsWith("find"));
        assertThat(CrudRepository.class.isAssignableFrom(AuditEntryRepository.class)).isFalse();
        assertThat(AuditEntry.class.getMethods()).extracting(Method::getName)
                .noneMatch(name -> name.startsWith("set"));
    }

    @Test
    @Tag("US-13.AC2")
    void aChangeToALoadedEntryIsNotWritten() {
        record();
        long id = onlyEntry().getId();

        transaction.executeWithoutResult(status -> ReflectionTestUtils.setField(
                entityManager.find(AuditEntry.class, id), "username", "rewritten"));

        assertThat(onlyEntry().getUsername()).isEqualTo("recorder-test");
    }

    private void record() {
        transaction.executeWithoutResult(status -> recorder.record(ACTOR, event()));
    }

    private AuditEvent event() {
        return new AuditEvent(AuditAction.USER_CREATED, AuditRecordType.USER, recordId, 7L,
                Map.of("department", "Old"), Map.of("department", "New"), "moved");
    }

    private AuditEntry onlyEntry() {
        List<AuditEntry> found = entityManager
                .createQuery("select e from AuditEntry e where e.recordId = :recordId", AuditEntry.class)
                .setParameter("recordId", recordId)
                .getResultList();
        assertThat(found).hasSize(1);
        return found.getFirst();
    }

    private long count() {
        return jdbc.queryForObject("select count(*) from audit_entries where record_id = ?", Long.class, recordId);
    }
}
