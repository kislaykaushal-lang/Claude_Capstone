package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationSetupTest {

    @Autowired
    private ApplicationContext context;

    @Test
    @Tag("NFR-06")
    void clockIsUtc() {
        assertThat(context.getBean(Clock.class).getZone()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    @Tag("NFR-05")
    void persistenceContextIsNotHeldOpenForTheWholeRequest() {
        assertThat(context.containsBean("openEntityManagerInViewInterceptor")).isFalse();
    }
}
