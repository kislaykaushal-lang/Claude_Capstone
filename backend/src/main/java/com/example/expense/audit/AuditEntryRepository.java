package com.example.expense.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

/**
 * Finders only, on purpose: it extends the empty {@link Repository} so that no save or delete method
 * exists. Entries are written by {@link AuditRecorder}.
 */
public interface AuditEntryRepository extends Repository<AuditEntry, Long> {

    Page<AuditEntry> findAll(Pageable pageable);
}
