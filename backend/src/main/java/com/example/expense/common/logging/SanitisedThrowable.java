package com.example.expense.common.logging;

import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.StackTraceElementProxy;
import java.util.Arrays;

/** A logged exception with its type and frames but without its message, at every level of the chain. */
record SanitisedThrowable(IThrowableProxy source) implements IThrowableProxy {

    static IThrowableProxy of(IThrowableProxy source) {
        return source == null ? null : new SanitisedThrowable(source);
    }

    @Override
    public String getMessage() {
        return source.getMessage() == null ? null : LogSanitiser.REDACTED;
    }

    @Override
    public String getClassName() {
        return source.getClassName();
    }

    @Override
    public StackTraceElementProxy[] getStackTraceElementProxyArray() {
        return source.getStackTraceElementProxyArray();
    }

    @Override
    public int getCommonFrames() {
        return source.getCommonFrames();
    }

    @Override
    public IThrowableProxy getCause() {
        return of(source.getCause());
    }

    @Override
    public IThrowableProxy[] getSuppressed() {
        IThrowableProxy[] suppressed = source.getSuppressed();
        return suppressed == null ? null
                : Arrays.stream(suppressed).map(SanitisedThrowable::of).toArray(IThrowableProxy[]::new);
    }

    @Override
    public boolean isCyclic() {
        return source.isCyclic();
    }
}
