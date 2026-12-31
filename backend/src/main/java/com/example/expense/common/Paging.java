package com.example.expense.common;

import org.springframework.data.domain.PageRequest;

/** Page limits for every list endpoint. Out-of-range values are refused, not silently capped. */
public final class Paging {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private Paging() {
    }

    /** Builds a zero-based page request from optional query parameters. */
    public static PageRequest of(Integer page, Integer size) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_SIZE : size;
        if (pageNumber < 0) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "page must be zero or greater.");
        }
        if (pageSize < 1 || pageSize > MAX_SIZE) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "size must be between 1 and " + MAX_SIZE + ".");
        }
        // The database query takes the offset as an int.
        if ((long) pageNumber * pageSize > Integer.MAX_VALUE) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "page is too large.");
        }
        return PageRequest.of(pageNumber, pageSize);
    }
}
