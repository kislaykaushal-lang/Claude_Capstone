package com.example.expense.common;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Uses a real server because MockMvc does not perform the servlet container's error dispatch. */
@Tag("NFR-02")
@Tag("NFR-06")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(ProblemErrorControllerTest.FailingFilterConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class ProblemErrorControllerTest {

    /** The id still on the request thread after the container has finished with it, by path. */
    private static final Map<String, String> LEFT_ON_THREAD = new ConcurrentHashMap<>();
    private static final String NOTHING = "nothing";

    @TestConfiguration(proxyBeanMethods = false)
    static class FailingFilterConfig {

        @Bean
        FilterRegistrationBean<Filter> failingFilter() {
            return aheadOfSecurity("/filter-failure", (request, response, chain) -> {
                throw new IllegalStateException("filter-detail-that-must-not-leak");
            });
        }

        @Bean
        FilterRegistrationBean<Filter> lateFailingFilter() {
            return aheadOfSecurity("/late-filter-failure", (request, response, chain) -> {
                response.getWriter().write("partial");
                response.flushBuffer();
                throw new ServletException("late-filter-detail-that-must-not-leak");
            });
        }

        @Bean
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> threadProbe() {
            return factory -> factory.addEngineValves(new ValveBase(true) {
                @Override
                public void invoke(Request request, Response response) throws IOException, ServletException {
                    String path = request.getRequestURI();
                    getNext().invoke(request, response);
                    String left = MDC.get(CorrelationIdFilter.MDC_KEY);
                    LEFT_ON_THREAD.put(path, left == null ? NOTHING : left);
                }
            });
        }

        /** Ahead of the security filters, so that the failure happens before authentication. */
        private static FilterRegistrationBean<Filter> aheadOfSecurity(String path, Filter filter) {
            FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
            registration.setName(path);
            registration.addUrlPatterns(path);
            registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1);
            return registration;
        }
    }

    @LocalServerPort
    private int port;

    @Test
    void failureInAFilterUsesTheSameErrorFormat(CapturedOutput output) throws Exception {
        HttpResponse<String> response = send("/filter-failure", "filter-1");

        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.headers().firstValue(CorrelationIdFilter.HEADER)).hasValue("filter-1");
        assertThat(response.body())
                .contains("\"code\":\"INTERNAL_ERROR\"", "\"correlationId\":\"filter-1\"",
                        "\"instance\":\"/filter-failure\"")
                .doesNotContain("filter-detail-that-must-not-leak", "Exception", "trace");
        assertThat(output.getOut().lines().filter(line -> line.contains("Request failed outside a controller")))
                .singleElement()
                .satisfies(line -> assertThat(line).contains("\"correlationId\":\"filter-1\""));
        // The container's own line is there too, and no ERROR line lacks the id.
        assertThat(errorLines(output))
                .anySatisfy(line -> assertThat(line).contains("org.apache.catalina.core.ContainerBase"))
                .allSatisfy(line -> assertThat(line).contains("\"correlationId\":\"filter-1\""));
        assertThat(LEFT_ON_THREAD).containsEntry("/filter-failure", NOTHING);
    }

    @Test
    void failureAfterTheResponseIsCommittedIsLoggedWithTheId(CapturedOutput output) throws Exception {
        try {
            send("/late-filter-failure", "late-1");
        } catch (IOException ex) {
            // The server may drop the connection, because it can no longer change the status.
            assertThat(ex).isNotNull();
        }

        awaitEntry("/late-filter-failure");
        assertThat(errorLines(output))
                .isNotEmpty()
                .allSatisfy(line -> assertThat(line).contains("\"correlationId\":\"late-1\""));
        assertThat(output.getAll()).doesNotContain("late-filter-detail-that-must-not-leak");
        assertThat(LEFT_ON_THREAD).containsEntry("/late-filter-failure", NOTHING);
    }

    @Test
    void callingTheErrorPathDirectlyIsNotFound() throws Exception {
        HttpResponse<String> response = send("/error", "direct-1");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("\"code\":\"NOT_FOUND\"", "\"correlationId\":\"direct-1\"");
    }

    private static List<String> errorLines(CapturedOutput output) {
        return output.getAll().lines().filter(line -> line.contains("\"level\":\"ERROR\"")).toList();
    }

    /** A committed response can reach the client before the server thread has finished. */
    private static void awaitEntry(String path) throws InterruptedException {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!LEFT_ON_THREAD.containsKey(path) && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
    }

    private HttpResponse<String> send(String path, String correlationId) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header(CorrelationIdFilter.HEADER, correlationId)
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
