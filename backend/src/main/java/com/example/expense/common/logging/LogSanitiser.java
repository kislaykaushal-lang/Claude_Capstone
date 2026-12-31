package com.example.expense.common.logging;

import ch.qos.logback.classic.spi.IThrowableProxy;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Removes exception text from a formatted log message. */
final class LogSanitiser {

    static final String REDACTED = "[redacted]";
    private static final String REPLACEMENT = Matcher.quoteReplacement(REDACTED);

    /** Hibernate writes the raw JDBC message, which quotes stored values, under these loggers. */
    private static final String HIBERNATE_JDBC_LOGGERS = "org.hibernate.orm.jdbc.";
    private static final Pattern SQL_ERROR_CODES =
            Pattern.compile("(HHH\\d+: )?ErrorCode: -?\\d+, SQLState: \\w+");

    /** Tomcat copies the outer exception's message into its own message text. */
    private static final String CONTAINER_LOGGERS = "org.apache.";
    private static final Pattern SERVLET_THREW =
            Pattern.compile("(threw exception \\[).*(\\] with root cause)", Pattern.DOTALL);

    /** An exception written into the text as {@code some.package.TypeException: message}. */
    private static final Pattern INLINE_EXCEPTION = Pattern.compile(
            "((?:\\p{javaJavaIdentifierPart}+\\.)+\\p{javaJavaIdentifierPart}*(?:Exception|Error|Throwable)): .*",
            Pattern.DOTALL);

    private LogSanitiser() {
    }

    static String message(String loggerName, String message, IThrowableProxy thrown) {
        if (message == null) {
            return null;
        }
        if (loggerName.startsWith(HIBERNATE_JDBC_LOGGERS) && !SQL_ERROR_CODES.matcher(message).matches()) {
            return REDACTED;
        }
        String result = message;
        for (String exceptionMessage : messagesOf(thrown)) {
            result = result.replace(exceptionMessage, REDACTED);
        }
        if (loggerName.startsWith(CONTAINER_LOGGERS)) {
            result = SERVLET_THREW.matcher(result).replaceAll("$1" + REPLACEMENT + "$2");
        }
        return INLINE_EXCEPTION.matcher(result).replaceAll("$1: " + REPLACEMENT);
    }

    /** Every message in the cause and suppressed chains, longest first so that none is left partly visible. */
    private static Set<String> messagesOf(IThrowableProxy thrown) {
        Set<String> messages = new TreeSet<>(Comparator.comparingInt(String::length).reversed()
                .thenComparing(Comparator.naturalOrder()));
        Set<IThrowableProxy> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<IThrowableProxy> pending = new ArrayDeque<>();
        if (thrown != null) {
            pending.add(thrown);
        }
        while (!pending.isEmpty()) {
            IThrowableProxy current = pending.remove();
            if (!seen.add(current)) {
                continue;
            }
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                messages.add(current.getMessage());
            }
            if (current.getCause() != null) {
                pending.add(current.getCause());
            }
            if (current.getSuppressed() != null) {
                Collections.addAll(pending, current.getSuppressed());
            }
        }
        return messages;
    }
}
