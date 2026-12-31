package com.example.expense.common.seed;

import com.example.expense.audit.AuditAction;
import com.example.expense.audit.AuditActor;
import com.example.expense.audit.AuditEvent;
import com.example.expense.audit.AuditRecordType;
import com.example.expense.audit.AuditRecorder;
import com.example.expense.common.DevelopmentProfiles;
import com.example.expense.common.MaxUtf8Bytes;
import com.example.expense.common.Role;
import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first users of an empty database: every role in {@code local} and {@code test}, and only a
 * bootstrap Admin elsewhere. Startup fails if the needed credentials are not configured.
 */
@Component
@EnableConfigurationProperties(SeedProperties.class)
class UserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);
    private static final int MAX_USERNAME_LENGTH = 50;

    private final SeedProperties properties;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditRecorder audit;
    private final Environment environment;

    UserSeeder(SeedProperties properties, UserRepository users, PasswordEncoder passwordEncoder,
            AuditRecorder audit, Environment environment) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        if (DevelopmentProfiles.isActive(environment)) {
            seedDevelopmentUsers();
        } else {
            seedBootstrapAdmin();
        }
    }

    private void seedDevelopmentUsers() {
        String password = requirePassword(properties.password(), "APP_SEED_PASSWORD");
        create("admin", password, Role.ADMIN, "IT", null);
        User manager = create("manager", password, Role.MANAGER, "Engineering", null);
        create("employee", password, Role.EMPLOYEE, "Engineering", manager.getId());
        create("finance1", password, Role.FINANCE, "Finance", null);
        create("finance2", password, Role.FINANCE, "Finance", null);
        create("auditor", password, Role.AUDITOR, "Audit", null);
    }

    private void seedBootstrapAdmin() {
        String username = properties.admin().username();
        if (username == null || username.isBlank() || username.length() > MAX_USERNAME_LENGTH) {
            throw refuse("Set APP_BOOTSTRAP_ADMIN_USERNAME to a name of 1 to 50 characters.");
        }
        String password = requirePassword(properties.admin().password(), "APP_BOOTSTRAP_ADMIN_PASSWORD");
        create(username, password, Role.ADMIN, null, null);
    }

    private static String requirePassword(String password, String variable) {
        if (password == null || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > MaxUtf8Bytes.PASSWORD) {
            throw refuse("Set " + variable + " to a password of at most 72 bytes.");
        }
        return password;
    }

    /** Logs the reason first, because exception messages are removed from log output. */
    private static IllegalStateException refuse(String reason) {
        log.error(reason);
        return new IllegalStateException(reason);
    }

    private User create(String username, String password, Role role, String department, Long managerId) {
        User user = users.save(
                new User(username, passwordEncoder.encode(password), Set.of(role), department, managerId));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("username", user.getUsername());
        values.put("roles", user.getRoles());
        values.put("department", user.getDepartment());
        values.put("managerId", user.getManagerId());
        values.put("active", user.isActive());
        audit.record(AuditActor.SYSTEM, new AuditEvent(AuditAction.USER_CREATED, AuditRecordType.USER,
                user.getId(), null, null, values, null));
        return user;
    }
}
