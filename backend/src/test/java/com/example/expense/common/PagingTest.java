package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@Tag("NFR-05")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ProbeController.class)
@WithMockUser
class PagingTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void defaultsToTheFirstPageOfTwenty() {
        assertThat(Paging.of(null, null)).isEqualTo(PageRequest.of(0, 20));
    }

    @Test
    void acceptsTheMaximumSize() {
        assertThat(Paging.of(2, 100)).isEqualTo(PageRequest.of(2, 100));
    }

    @ParameterizedTest
    @CsvSource({"0, 101", "0, 0", "0, -1", "-1, 20", "2147483647, 100", "21474837, 100", "1073741824, 2"})
    void refusesOutOfRangeValues(int page, int size) {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> Paging.of(page, size))
                .extracting(ApiException::code)
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }

    @ParameterizedTest
    @CsvSource({"21474836, 100", "2147483647, 1"})
    void acceptsTheLargestOffsetsThatFitAnInt(int page, int size) {
        assertThat(Paging.of(page, size)).isEqualTo(PageRequest.of(page, size));
    }

    @Test
    void pageWithAnOffsetBeyondAnIntIsABadRequest() throws Exception {
        mvc.perform(get("/probe/page").param("page", "2147483647").param("size", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void pageSizeOverTheMaximumIsABadRequest() throws Exception {
        mvc.perform(get("/probe/page").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void nonNumericSizeIsABadRequest() throws Exception {
        mvc.perform(get("/probe/page").param("size", "many"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}
