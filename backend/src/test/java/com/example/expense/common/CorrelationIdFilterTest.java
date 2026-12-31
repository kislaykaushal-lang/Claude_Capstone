package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@Tag("NFR-06")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ProbeController.class)
@WithMockUser
class CorrelationIdFilterTest {

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"a", "Client-Id-123",
            "0123456789012345678901234567890123456789012345678901234567890123"})
    void wellFormedIdIsEchoed(String supplied) throws Exception {
        assertThat(responseId(supplied)).isEqualTo(supplied);
    }

    @Test
    void idIsGeneratedWhenNoneIsSupplied() throws Exception {
        String generated = mvc.perform(get("/probe/page")).andReturn()
                .getResponse().getHeader(CorrelationIdFilter.HEADER);

        assertThat(UUID.fromString(generated)).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "has space", "under_score", "line\nbreak", "{\"json\":1}",
            "01234567890123456789012345678901234567890123456789012345678901234"})
    void malformedIdIsReplaced(String supplied) throws Exception {
        String returned = responseId(supplied);

        assertThat(returned).isNotEqualTo(supplied);
        assertThat(UUID.fromString(returned)).isNotNull();
    }

    @Test
    void idDoesNotStayOnTheThreadAfterTheRequest() throws Exception {
        responseId("leftover-check");

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
    }

    private String responseId(String supplied) throws Exception {
        return mvc.perform(get("/probe/page").header(CorrelationIdFilter.HEADER, supplied)).andReturn()
                .getResponse().getHeader(CorrelationIdFilter.HEADER);
    }
}
