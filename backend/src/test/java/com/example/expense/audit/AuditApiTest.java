package com.example.expense.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("FR-14")
@Tag("NFR-04")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditApiTest {

    private static final String PATH = "/api/v1/audit";
    private static final RequestPostProcessor AUDITOR = user("auditor").roles("AUDITOR");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JsonMapper json;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoSpyBean
    private AuditEntryRepository entries;

    @Value("${app.seed.password}")
    private String seedPassword;

    @Test
    void entriesAreListedOldestFirstAndSeedChangesAreBySystem() throws Exception {
        JsonNode page = json.readTree(body("100"));

        List<Instant> times = new ArrayList<>();
        page.get("items").forEach(item -> times.add(Instant.parse(item.get("occurredAt").asString())));
        assertThat(times).hasSizeGreaterThanOrEqualTo(6).isSorted();
        JsonNode first = page.get("items").get(0);
        assertThat(first.get("username").asString()).isEqualTo("SYSTEM");
        assertThat(first.get("actorId").isNull()).isTrue();
        assertThat(first.get("action").asString()).isEqualTo("USER_CREATED");
        assertThat(first.get("recordType").asString()).isEqualTo("USER");
        assertThat(first.get("newValues").get("username").asString()).isEqualTo("admin");
        assertThat(page.get("totalElements").asLong()).isGreaterThanOrEqualTo(6);
    }

    @Test
    @Tag("US-13.AC1")
    @Transactional
    void entriesAreSortedByTimeThenIdWhateverTheInsertionOrder() throws Exception {
        // Older than any seeded entry, so these four lead the list. Rolled back after the test.
        insert(900_001, "2000-01-02T00:00:00Z");
        insert(900_002, "2000-01-01T00:00:00Z");
        insert(900_004, "2000-01-03T00:00:00Z");
        insert(900_003, "2000-01-03T00:00:00Z");

        List<Long> ids = new ArrayList<>();
        json.readTree(body("4")).get("items").forEach(item -> ids.add(item.get("id").asLong()));

        assertThat(ids).containsExactly(900_002L, 900_001L, 900_003L, 900_004L);
        // SQL leaves tied rows unordered, so the rows alone cannot prove the id tie-break.
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(entries).findAll(page.capture());
        assertThat(page.getValue().getSort()).containsExactly(Sort.Order.asc("occurredAt"), Sort.Order.asc("id"));
    }

    @Test
    @Tag("NFR-02")
    void theAuditTrailHoldsNoPasswordOrHash() throws Exception {
        assertThat(body("100"))
                .contains("USER_CREATED")
                .doesNotContain(seedPassword, "$2a$", "$2b$", "password");
    }

    @Test
    @Tag("NFR-05")
    void theListIsPagedWithADefaultOfTwentyAndAMaximumOfOneHundred() throws Exception {
        mvc.perform(get(PATH).with(AUDITOR)).andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.page").value(0));
        mvc.perform(get(PATH).param("size", "2").param("page", "1").with(AUDITOR))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.page").value(1));
        mvc.perform(get(PATH).param("size", "101").with(AUDITOR)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @Tag("US-13.AC2")
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void noRequestChangesTheAuditTrail(String method) throws Exception {
        List<Map<String, Object>> before = snapshot();

        mvc.perform(request(HttpMethod.valueOf(method), PATH).with(AUDITOR)).andExpect(status().isMethodNotAllowed());
        mvc.perform(request(HttpMethod.valueOf(method), PATH + "/1").with(AUDITOR)).andExpect(status().isNotFound());

        assertThat(snapshot()).isEqualTo(before);
    }

    private String body(String size) throws Exception {
        return mvc.perform(get(PATH).param("size", size).with(AUDITOR)).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
    }

    private void insert(long id, String occurredAt) {
        jdbc.update("insert into audit_entries (id, username, action, occurred_at, record_type, record_id) "
                + "values (?, 'ordering', 'USER_CREATED', ?, 'USER', 1)", id, OffsetDateTime.parse(occurredAt));
    }

    /** Every column of every entry. */
    private List<Map<String, Object>> snapshot() {
        return jdbc.queryForList("select * from audit_entries order by id");
    }
}
