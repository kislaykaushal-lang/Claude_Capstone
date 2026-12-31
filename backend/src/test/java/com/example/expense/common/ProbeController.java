package com.example.expense.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoints that drive the common web plumbing. {@code @TestComponent} keeps it out of
 * component scanning; tests that need it import it.
 */
@TestComponent
@RestController
class ProbeController {

    static final long CURRENT_VERSION = 3;
    static final String INTERNAL_MESSAGE = "internal-detail-that-must-not-leak";

    record Body(@NotBlank String title) {
    }

    @PostMapping("/probe/body")
    Body body(@Valid @RequestBody Body body) {
        return body;
    }

    @PutMapping("/probe/versioned")
    ResponseEntity<Void> versioned(
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        ETags.requireCurrent(ETags.requireIfMatch(ifMatch), CURRENT_VERSION);
        return ResponseEntity.ok().eTag(ETags.of(CURRENT_VERSION + 1)).build();
    }

    @GetMapping("/probe/page")
    Map<String, Integer> page(@RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        PageRequest request = Paging.of(page, size);
        return Map.of("page", request.getPageNumber(), "size", request.getPageSize());
    }

    @GetMapping("/probe/fail/{kind}")
    void fail(@PathVariable String kind) {
        throw switch (kind) {
            case "optimistic-lock" -> new ObjectOptimisticLockingFailureException(INTERNAL_MESSAGE, null);
            case "constraint" -> new DataIntegrityViolationException(INTERNAL_MESSAGE);
            default -> new IllegalStateException(INTERNAL_MESSAGE);
        };
    }
}
