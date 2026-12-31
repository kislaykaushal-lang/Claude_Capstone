package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

/** Positive control for {@link ApplicationSetupTest}: proves the bean name it looks for is the real one. */
@Tag("NFR-05")
@SpringBootTest(properties = "spring.jpa.open-in-view=true")
@ActiveProfiles("test")
class OpenInViewControlTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void theInterceptorExistsWhenOpenInViewIsOn() {
        assertThat(context.containsBean("openEntityManagerInViewInterceptor")).isTrue();
    }
}
