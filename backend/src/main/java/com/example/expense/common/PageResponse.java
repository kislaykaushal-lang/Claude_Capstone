package com.example.expense.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** The body of every list endpoint. */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements) {

    public static <S, T> PageResponse<T> of(Page<S> source, Function<S, T> mapper) {
        return new PageResponse<>(source.getContent().stream().map(mapper).toList(), source.getNumber(),
                source.getSize(), source.getTotalElements());
    }
}
