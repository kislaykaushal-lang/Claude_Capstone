package com.example.expense.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.LoggerContextVO;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Marker;
import org.slf4j.event.KeyValuePair;

/** A log event whose message and exception have been sanitised. Raw arguments are not exposed. */
final class SanitisedEvent implements ILoggingEvent {

    private final ILoggingEvent source;
    private final String message;
    private final IThrowableProxy thrown;

    SanitisedEvent(ILoggingEvent source) {
        this.source = source;
        this.message = LogSanitiser.message(source.getLoggerName(), source.getFormattedMessage(),
                source.getThrowableProxy());
        this.thrown = SanitisedThrowable.of(source.getThrowableProxy());
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public String getFormattedMessage() {
        return message;
    }

    @Override
    public Object[] getArgumentArray() {
        return null;
    }

    @Override
    public IThrowableProxy getThrowableProxy() {
        return thrown;
    }

    @Override
    public String getThreadName() {
        return source.getThreadName();
    }

    @Override
    public Level getLevel() {
        return source.getLevel();
    }

    @Override
    public String getLoggerName() {
        return source.getLoggerName();
    }

    @Override
    public LoggerContextVO getLoggerContextVO() {
        return source.getLoggerContextVO();
    }

    @Override
    public StackTraceElement[] getCallerData() {
        return source.getCallerData();
    }

    @Override
    public boolean hasCallerData() {
        return source.hasCallerData();
    }

    @Override
    public List<Marker> getMarkerList() {
        return source.getMarkerList();
    }

    @Override
    public Map<String, String> getMDCPropertyMap() {
        return source.getMDCPropertyMap();
    }

    @Override
    @SuppressWarnings("deprecation")
    public Map<String, String> getMdc() {
        return source.getMdc();
    }

    @Override
    public long getTimeStamp() {
        return source.getTimeStamp();
    }

    @Override
    public int getNanoseconds() {
        return source.getNanoseconds();
    }

    @Override
    public Instant getInstant() {
        return source.getInstant();
    }

    @Override
    public long getSequenceNumber() {
        return source.getSequenceNumber();
    }

    @Override
    public List<KeyValuePair> getKeyValuePairs() {
        return source.getKeyValuePairs();
    }

    @Override
    public void prepareForDeferredProcessing() {
        source.prepareForDeferredProcessing();
    }
}
