package com.example.expense.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("NFR-02")
class LogSanitiserTest {

    private static final String SECRET = "s3cret-value";
    private static final String APPLICATION_LOGGER = "com.example.expense.Somewhere";
    private static final String TOMCAT_LOGGER = "org.apache.catalina.core.ContainerBase.[Tomcat]";

    @Test
    void exceptionKeepsItsTypesAndFramesButNoMessageAtAnyLevel() {
        IllegalStateException failure = new IllegalStateException("outer " + SECRET,
                new IllegalArgumentException("cause " + SECRET));
        failure.addSuppressed(new UnsupportedOperationException("suppressed " + SECRET));

        String logged = ThrowableProxyUtil.asString(SanitisedThrowable.of(new ThrowableProxy(failure)));

        assertThat(logged)
                .contains("java.lang.IllegalStateException: [redacted]",
                        "Caused by: java.lang.IllegalArgumentException: [redacted]",
                        "Suppressed: java.lang.UnsupportedOperationException: [redacted]",
                        "at com.example.expense.common.logging.LogSanitiserTest")
                .doesNotContain(SECRET);
    }

    @Test
    void anOverriddenTextFormDoesNotBringTheMessageBack() {
        RuntimeException failure = new RuntimeException(SECRET) {
            @Override
            public String toString() {
                return "custom " + SECRET;
            }
        };

        assertThat(ThrowableProxyUtil.asString(SanitisedThrowable.of(new ThrowableProxy(failure))))
                .doesNotContain(SECRET);
    }

    @Test
    void messagesOfTheAttachedExceptionAreRemovedFromTheText() {
        IThrowableProxy thrown = new ThrowableProxy(
                new IllegalStateException("outer", new IllegalArgumentException(SECRET)));

        assertThat(LogSanitiser.message(APPLICATION_LOGGER, "Failed because " + SECRET, thrown))
                .isEqualTo("Failed because [redacted]");
    }

    @Test
    void containerTextAboutAnOuterExceptionIsRemoved() {
        IThrowableProxy rootCause = new ThrowableProxy(new IllegalStateException("other"));

        assertThat(LogSanitiser.message(TOMCAT_LOGGER,
                "Servlet.service() threw exception [wrapped " + SECRET + "\nmore] with root cause", rootCause))
                .isEqualTo("Servlet.service() threw exception [[redacted]] with root cause");
    }

    @Test
    void anExceptionWrittenIntoTheTextLosesItsMessage() {
        assertThat(LogSanitiser.message(APPLICATION_LOGGER, "Cancelling refresh: "
                + "org.example.BeanCreationException: value " + SECRET + "\nnested " + SECRET, null))
                .isEqualTo("Cancelling refresh: org.example.BeanCreationException: [redacted]");
    }

    @Test
    void rawDatabaseTextFromHibernateIsRemoved() {
        assertThat(LogSanitiser.message("org.hibernate.orm.jdbc.error",
                "Value too long for column: '" + SECRET + "'", null))
                .isEqualTo("[redacted]");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "org.hibernate.orm.jdbc.error | HHH000247: ErrorCode: 23505, SQLState: 23505",
            "org.hibernate.orm.jdbc.error | ErrorCode: -1, SQLState: HY000",
            "com.example.expense.Somewhere | Request failed with status 500",
            "org.apache.catalina.core.StandardService | Starting service [Tomcat]"})
    void textWithoutExceptionMessagesIsUnchanged(String logger, String message) {
        assertThat(LogSanitiser.message(logger, message, null)).isEqualTo(message);
    }
}
