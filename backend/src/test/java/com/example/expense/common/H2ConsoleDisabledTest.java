package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Runs with no active profile, the way a non-local deployment would. */
@Tag("NFR-02")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class H2ConsoleDisabledTest {

    @DynamicPropertySource
    static void signingKey(DynamicPropertyRegistry registry) {
        String key = UUID.randomUUID() + "-" + UUID.randomUUID();
        registry.add("app.security.jwt.signing-key", () -> key);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${app.seed.admin.username}")
    private String adminUsername;

    @Value("${app.seed.admin.password}")
    private String adminPassword;

    @Test
    void consoleIsNotServedOutsideTheLocalProfile() throws Exception {
        assertThat(send(request("/h2-console/").build()).statusCode()).isEqualTo(401);

        // Even a signed-in caller finds nothing there.
        assertThat(send(request("/h2-console/").header("Authorization", "Bearer " + adminToken()).build())
                .statusCode()).isEqualTo(404);
    }

    @Test
    @Tag("FR-01")
    void onlyTheBootstrapAdminIsSeeded() {
        assertThat(jdbc.queryForList("select username from users", String.class)).containsExactly(adminUsername);
        assertThat(jdbc.queryForList("select role from user_roles", String.class)).containsExactly("ADMIN");
        assertThat(jdbc.queryForList("select username from audit_entries", String.class)).containsExactly("SYSTEM");
    }

    private String adminToken() throws Exception {
        HttpResponse<String> response = send(request("/api/v1/auth/token")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"username\":\"" + adminUsername + "\",\"password\":\"" + adminPassword + "\"}"))
                .build());
        Matcher token = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(response.body());
        assertThat(token.find()).isTrue();
        return token.group(1);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private static HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
