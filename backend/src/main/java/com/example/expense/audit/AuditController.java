package com.example.expense.audit;

import com.example.expense.common.PageResponse;
import com.example.expense.common.Paging;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read access for Auditors; the role is enforced in the security filter chain. */
@RestController
public class AuditController {

    private final AuditQueryService audit;

    AuditController(AuditQueryService audit) {
        this.audit = audit;
    }

    @GetMapping("/api/v1/audit")
    PageResponse<AuditEntryResponse> list(@RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return audit.list(Paging.of(page, size));
    }
}
