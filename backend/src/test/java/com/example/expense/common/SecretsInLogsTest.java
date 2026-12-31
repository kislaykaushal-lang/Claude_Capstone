package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/**
 * Reads the real log output of a real server, including the servlet container's own logger and
 * Hibernate's, to show that passwords, tokens and exception messages are not written.
 */
@Tag("NFR-02")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({ProbeController.class, SecretsInLogsTest.LeakyFilterConfig.class})
@ExtendWith(OutputCaptureExtension.class)
class SecretsInLogsTest {

    private static final String OUTER_SECRET = "password=outer-Pa55word";
    private static final String INNER_SECRET = "token=inner-t0ken-value";

    @TestConfiguration(proxyBeanMethods = false)
    static class LeakyFilterConfig {

        @Bean
        FilterRegistrationBean<Filter> leakyFilter() {
            FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>((request, response, chain) -> {
                throw new ServletException("wrapper " + OUTER_SECRET, new IllegalStateException(INNER_SECRET));
            });
            registration.addUrlPatterns("/leaky-filter");
            registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1);
            return registration;
        }
    }

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository users;

    @Value("${app.seed.password}")
    private String seedPassword;

    @Test
    void signingInAndUsingTokensLogsNeitherPasswordsNorTokens(CapturedOutput output) throws Exception {
        String wrong = "wrong-Pa55word-" + UUID.randomUUID();
        String tooLong = "too-long-Pa55word-".repeat(5);
        String broken = "broken-Pa55word-" + UUID.randomUUID();

        String token = token(seedPassword);
        assertThat(login("{\"username\":\"auditor\",\"password\":\"" + wrong + "\"}").statusCode()).isEqualTo(401);
        assertThat(login("{\"username\":\"auditor\",\"password\":\"" + tooLong + "\"}").statusCode()).isEqualTo(400);
        assertThat(login("{\"username\":\"auditor\",\"password\":\"" + broken).statusCode()).isEqualTo(400);
        assertThat(get("/api/v1/audit", token).statusCode()).isEqualTo(200);
        assertThat(get("/api/v1/audit", token + "x").statusCode()).isEqualTo(401);
        assertThat(get("/probe/fail/unexpected", token).statusCode()).isEqualTo(500);

        assertThat(output.getAll())
                .contains("Unhandled error")
                .doesNotContain(seedPassword, wrong, tooLong, broken, token);
    }

    @Test
    void aControllerFailureIsLoggedWithTypeAndFramesButNoMessage(CapturedOutput output) throws Exception {
        assertThat(get("/probe/fail/unexpected", token(seedPassword)).statusCode()).isEqualTo(500);

        assertThat(lines(output, "Unhandled error"))
                .singleElement()
                .satisfies(line -> assertThat(line).contains("java.lang.IllegalStateException",
                        "at com.example.expense.common.ProbeController.fail"));
        assertThat(output.getAll()).doesNotContain(ProbeController.INTERNAL_MESSAGE);
    }

    @Test
    void theContainerLoggerDoesNotWriteExceptionMessages(CapturedOutput output) throws Exception {
        assertThat(get("/leaky-filter", null).statusCode()).isEqualTo(500);

        assertThat(lines(output, "\"logger\":\"org.apache.catalina.core.ContainerBase")
                .stream().filter(line -> line.contains("\"level\":\"ERROR\"")))
                .singleElement()
                .satisfies(line -> assertThat(line).contains("threw exception",
                        "\"type\":\"java.lang.IllegalStateException\"", "\"stack_trace\"",
                        "at com.example.expense.common.SecretsInLogsTest"));
        assertThat(output.getAll()).doesNotContain("outer-Pa55word", "inner-t0ken-value");
    }

    @Test
    void hibernateDoesNotWriteStoredValuesWhenAConstraintFails(CapturedOutput output) {
        String name = "secretname-" + UUID.randomUUID().toString().substring(0, 8);
        users.saveAndFlush(user(name, "not-a-real-hash"));

        assertThatThrownBy(() -> users.saveAndFlush(user(name, "not-a-real-hash")))
                .isInstanceOf(DataIntegrityViolationException.class)
                // The database really does quote the value, so the check below is meaningful.
                .hasStackTraceContaining(name);

        assertThat(lines(output, "\"logger\":\"org.hibernate.orm.jdbc.error\""))
                .isNotEmpty()
                .anySatisfy(line -> assertThat(line).contains("SQLState"));
        assertThat(output.getAll()).doesNotContain(name);
    }

    @Test
    void hibernateDoesNotWriteAPasswordHashThatIsRejected(CapturedOutput output) {
        String hash = "rejected-hash-" + "h".repeat(80);

        assertThatThrownBy(() -> users.saveAndFlush(user("hash-" + UUID.randomUUID(), hash)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("rejected-hash-");

        assertThat(lines(output, "\"logger\":\"org.hibernate.orm.jdbc.error\"")).isNotEmpty();
        assertThat(output.getAll()).doesNotContain("rejected-hash-");
    }

    private static User user(String name, String hash) {
        return new User(name, hash, Set.of(Role.EMPLOYEE), null, null);
    }

    private static List<String> lines(CapturedOutput output, String containing) {
        return output.getAll().lines().filter(line -> line.contains(containing)).toList();
    }

    private String token(String password) throws Exception {
        HttpResponse<String> response = login("{\"username\":\"auditor\",\"password\":\"" + password + "\"}");
        Matcher token = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(response.body());
        assertThat(token.find()).isTrue();
        return token.group(1);
    }

    private HttpResponse<String> login(String body) throws IOException, InterruptedException {
        return send(request("/api/v1/auth/token").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private HttpResponse<String> get(String path, String token) throws IOException, InterruptedException {
        HttpRequest.Builder request = request(path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return send(request.build());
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
