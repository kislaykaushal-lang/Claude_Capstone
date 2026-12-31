package com.example.expense.common;

import jakarta.servlet.ServletRequestEvent;
import jakarta.servlet.ServletRequestListener;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * Removes the correlation id that {@link CorrelationIdFilter} leaves on the thread after a failed
 * request. The container calls this after it has logged the failure and dispatched the error page.
 */
@Component
class CorrelationIdCleanup implements ServletRequestListener {

    @Override
    public void requestDestroyed(ServletRequestEvent event) {
        MDC.remove(CorrelationIdFilter.MDC_KEY);
    }
}
