package com.example.expense.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.expense.ExpenseApplication;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts the whole application with a missing secret. The reason must be both thrown and readable in
 * the log, although exception messages are removed from log output.
 */
@Tag("NFR-02")
@ExtendWith(OutputCaptureExtension.class)
class StartupRequirementsTest {

    private static final String KEY = UUID.randomUUID() + "-" + UUID.randomUUID();

    @Test
    void startupFailsWithoutASigningKeyOutsideLocalAndTest(CapturedOutput output) {
        assertStartupFails(output, "set APP_JWT_SIGNING_KEY", "--app.security.jwt.signing-key=");
    }

    @Test
    @Tag("FR-01")
    void startupFailsWithoutABootstrapAdminPasswordOutsideLocalAndTest(CapturedOutput output) {
        assertStartupFails(output, "Set APP_BOOTSTRAP_ADMIN_PASSWORD",
                "--app.security.jwt.signing-key=" + KEY, "--app.seed.admin.password=");
    }

    @Test
    @Tag("FR-01")
    void startupFailsWithoutABootstrapAdminNameOutsideLocalAndTest(CapturedOutput output) {
        assertStartupFails(output, "Set APP_BOOTSTRAP_ADMIN_USERNAME",
                "--app.security.jwt.signing-key=" + KEY, "--app.seed.admin.username=");
    }

    @Test
    void theLocalProfileFailsWithoutASeedPassword(CapturedOutput output) {
        assertStartupFails(output, "Set APP_SEED_PASSWORD", "--spring.profiles.active=local",
                "--spring.datasource.url=jdbc:h2:mem:startup-check", "--app.seed.password=");
    }

    private static void assertStartupFails(CapturedOutput output, String reason, String... arguments) {
        List<String> all = new ArrayList<>(List.of(arguments));
        all.add("--server.port=0");

        assertThatThrownBy(() -> {
            try (ConfigurableApplicationContext context =
                    SpringApplication.run(ExpenseApplication.class, all.toArray(String[]::new))) {
                assertThat(context.isRunning()).isFalse();
            }
        }).hasStackTraceContaining(reason);
        assertThat(output.getAll()).contains(reason);
    }
}
