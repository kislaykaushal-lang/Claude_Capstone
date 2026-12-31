package com.example.expense.org;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.example.expense.common.Role;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;

@Tag("FR-01")
@SpringBootTest
@ActiveProfiles("test")
class UserPersistenceTest {

    @Autowired
    private UserRepository users;

    @Test
    void usernamesAreUniqueIgnoringCase() {
        String name = "Case-" + UUID.randomUUID();
        users.saveAndFlush(user(name));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> users.saveAndFlush(user(name.toUpperCase())));
    }

    @Test
    @Tag("NFR-03")
    void aStaleUpdateIsRefused() {
        User saved = users.saveAndFlush(user("version-" + UUID.randomUUID()));
        User first = users.findById(saved.getId()).orElseThrow();
        User stale = users.findById(saved.getId()).orElseThrow();
        first.deactivate();
        users.saveAndFlush(first);
        stale.deactivate();

        assertThatExceptionOfType(OptimisticLockingFailureException.class)
                .isThrownBy(() -> users.saveAndFlush(stale));
        assertThat(users.findById(saved.getId()).orElseThrow().getVersion()).isEqualTo(saved.getVersion() + 1);
    }

    private static User user(String name) {
        return new User(name, "not-a-real-hash", Set.of(Role.EMPLOYEE), null, null);
    }
}
