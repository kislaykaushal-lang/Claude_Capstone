package com.example.expense.common.logging;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.nio.charset.StandardCharsets;
import org.slf4j.LoggerFactory;
import org.springframework.boot.logging.logback.StructuredLogEncoder;
import org.springframework.boot.logging.structured.StructuredLogFormatter;

/**
 * The single point every log line passes through (NFR-02). It removes exception messages, which can
 * carry passwords, tokens or stored values, and then writes Spring Boot's built-in ECS JSON. Exception
 * types and stack frames are kept. Selected with {@code logging.structured.format.console}.
 */
public final class SanitisingLogFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private final StructuredLogEncoder ecs = new StructuredLogEncoder();

    public SanitisingLogFormatter() {
        // Spring Boot has already put its Environment into the logger context when this is created.
        ecs.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        ecs.setFormat("ecs");
        ecs.setCharset(StandardCharsets.UTF_8);
        ecs.start();
    }

    @Override
    public String format(ILoggingEvent event) {
        return new String(ecs.encode(new SanitisedEvent(event)), StandardCharsets.UTF_8);
    }
}
