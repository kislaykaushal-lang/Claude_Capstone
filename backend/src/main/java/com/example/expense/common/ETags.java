package com.example.expense.common;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Record versions as strong entity tags. Callers first read the {@code If-Match} header with
 * {@link #requireIfMatch} before loading the record, then compare with {@link #requireCurrent}.
 */
public final class ETags {

    private static final Pattern VERSION_TAG = Pattern.compile("\"(\\d{1,18})\"");

    private ETags() {
    }

    public static String of(long version) {
        return "\"" + version + "\"";
    }

    /**
     * Returns the version named by an {@code If-Match} header value. A missing header is 428.
     * Wildcards, weak tags and lists are 400 because they would weaken the version check.
     */
    public static long requireIfMatch(String ifMatch) {
        if (ifMatch == null || ifMatch.isBlank()) {
            throw new ApiException(ErrorCode.PRECONDITION_REQUIRED, "The If-Match header is required.");
        }
        Matcher matcher = VERSION_TAG.matcher(ifMatch.strip());
        if (!matcher.matches()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED,
                    "The If-Match header must be a single quoted version, for example \"3\".");
        }
        return Long.parseLong(matcher.group(1));
    }

    public static void requireCurrent(long expectedVersion, long currentVersion) {
        if (expectedVersion != currentVersion) {
            throw new ApiException(ErrorCode.CONCURRENT_MODIFICATION,
                    "The record has changed since it was read.");
        }
    }
}
