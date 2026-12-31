package com.example.expense.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class TimeConfig {

    /** The one source of "now". Business dates and audit timestamps are UTC. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
