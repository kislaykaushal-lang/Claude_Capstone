package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.expense.ExpenseApplication;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

/** {@link H2ConsoleLocalProfileTest} shows that the {@code local} profile still starts with it. */
@Tag("NFR-02")
@ExtendWith(OutputCaptureExtension.class)
class H2ConsoleGuardTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "--spring.profiles.active=",
            "--spring.profiles.active=test",
            "--spring.main.lazy-initialization=true"})
    void startupFailsWhenTheConsoleIsEnabledOutsideTheLocalProfile(String argument, CapturedOutput output) {
        String[] arguments = {
                argument,
                "--spring.h2.console.enabled=true",
                "--app.security.jwt.signing-key=" + UUID.randomUUID() + "-" + UUID.randomUUID(),
                "--server.port=0"};
        String reason = "The H2 console is allowed only in the local profile";

        assertThatThrownBy(() -> {
            try (ConfigurableApplicationContext context = SpringApplication.run(ExpenseApplication.class, arguments)) {
                assertThat(context.isRunning()).isFalse();
            }
        }).hasStackTraceContaining(reason);
        assertThat(output.getAll()).contains(reason);
    }
}
