package com.example.expense.common.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.expense.common.Role;
import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@Tag("FR-01")
@SpringBootTest
@ActiveProfiles("test")
class DevelopmentSeedTest {

    @Autowired
    private UserRepository users;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserSeeder seeder;

    @Test
    void everyRoleIsSeededWithTwoFinanceUsers() {
        assertUser("admin", Role.ADMIN);
        assertUser("manager", Role.MANAGER);
        assertUser("employee", Role.EMPLOYEE);
        assertUser("finance1", Role.FINANCE);
        assertUser("finance2", Role.FINANCE);
        assertUser("auditor", Role.AUDITOR);
        assertThat(user("employee").getManagerId()).isEqualTo(user("manager").getId());
    }

    @Test
    @Tag("FR-14")
    void eachSeededUserIsAuditedOnceAndADatabaseWithUsersIsLeftAlone() {
        long before = users.count();

        seeder.run(new DefaultApplicationArguments());

        assertThat(users.count()).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from audit_entries where username = 'SYSTEM'", Long.class))
                .isEqualTo(6L);
    }

    private void assertUser(String name, Role role) {
        assertThat(user(name).getRoles()).containsExactly(role);
        assertThat(user(name).isActive()).isTrue();
    }

    private User user(String name) {
        return users.findByUsernameKey(name).orElseThrow();
    }
}
