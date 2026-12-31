package com.example.expense.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.expense.common.Role;
import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@Tag("FR-01")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationTest {

    private static final String TOKEN_PATH = "/api/v1/auth/token";
    private static final String PROTECTED_PATH = "/api/v1/audit";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtEncoder jwtEncoder;
    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JsonMapper json;

    @Value("${app.seed.password}")
    private String seedPassword;

    @Test
    void validCredentialsGiveABearerTokenThatExpiresAfterThirtyMinutes() throws Exception {
        String token = token("auditor", seedPassword);

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getSubject())
                .isEqualTo(users.findByUsernameKey("auditor").orElseThrow().getId().toString());
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
        login("auditor", seedPassword)
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800));
    }

    @Test
    void usernameIsMatchedIgnoringCase() throws Exception {
        login("AuDiToR", seedPassword).andExpect(status().isOk());
    }

    @Test
    void validTokenGrantsAccess() throws Exception {
        withToken(token("auditor", seedPassword)).andExpect(status().isOk());
    }

    @Test
    @Tag("US-01.AC1")
    void requestWithoutATokenIsUnauthorizedAndGetsNoData() throws Exception {
        ResultActions result = mvc.perform(get(PROTECTED_PATH).header("X-Correlation-Id", "no-token"));

        assertUnauthorized(result)
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.correlationId").value("no-token"))
                .andExpect(jsonPath("$.instance").value(PROTECTED_PATH))
                .andExpect(jsonPath("$.items").doesNotExist());
    }

    @ParameterizedTest
    @Tag("US-01.AC1")
    @ValueSource(strings = {"/api/v1/anything-else", TOKEN_PATH, "/h2-console/"})
    void everyOtherPathAlsoNeedsAToken(String path) throws Exception {
        assertUnauthorized(mvc.perform(get(path)));
    }

    @ParameterizedTest
    @Tag("US-01.AC1")
    @ValueSource(strings = {"Bearer", "Bearer not-a-token", "Basic YXVkaXRvcjp4"})
    void unusableAuthorizationHeaderIsUnauthorized(String authorization) throws Exception {
        assertUnauthorized(mvc.perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, authorization)));
    }

    @Test
    @Tag("US-01.AC1")
    void tamperedTokenIsUnauthorized() throws Exception {
        String[] parts = token("employee", seedPassword).split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long auditorId = users.findByUsernameKey("auditor").orElseThrow().getId();
        String forged = payload.replaceFirst("\"sub\":\"\\d+\"", "\"sub\":\"" + auditorId + "\"");
        assertThat(forged).isNotEqualTo(payload);

        assertUnauthorized(withToken(parts[0] + "." + encode(forged) + "." + parts[2]));
        char first = parts[2].charAt(0) == 'A' ? 'B' : 'A';
        assertUnauthorized(withToken(parts[0] + "." + parts[1] + "." + first + parts[2].substring(1)));
    }

    @Test
    @Tag("US-01.AC1")
    void expiredTokenIsUnauthorized() throws Exception {
        Instant now = Instant.now();

        assertUnauthorized(withToken(sign(jwtEncoder, claimsFor("auditor")
                .issuedAt(now.minus(Duration.ofMinutes(40)))
                .expiresAt(now.minus(Duration.ofMinutes(10))))));
    }

    @Test
    @Tag("US-01.AC1")
    void tokenWithoutExpiryIsUnauthorized() throws Exception {
        assertUnauthorized(withToken(sign(jwtEncoder, claimsFor("auditor").issuedAt(Instant.now()))));
    }

    @Test
    @Tag("US-01.AC1")
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        JwtEncoder otherKey = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                (UUID.randomUUID() + "-" + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8), "HmacSHA256")));

        assertUnauthorized(withToken(sign(otherKey, claimsFor("auditor").expiresAt(inTenMinutes()))));
    }

    @Test
    @Tag("US-01.AC1")
    void unsignedTokenIsUnauthorized() throws Exception {
        long auditorId = users.findByUsernameKey("auditor").orElseThrow().getId();
        String unsigned = encode("{\"alg\":\"none\"}") + "." + encode("{\"sub\":\"" + auditorId
                + "\",\"exp\":" + inTenMinutes().getEpochSecond() + "}") + ".";

        assertUnauthorized(withToken(unsigned));
    }

    @ParameterizedTest
    @Tag("US-01.AC1")
    @ValueSource(strings = {"999999999", "auditor", "-1"})
    void signedTokenNamingNoUserIsUnauthorized(String subject) throws Exception {
        assertUnauthorized(withToken(sign(jwtEncoder,
                JwtClaimsSet.builder().subject(subject).expiresAt(inTenMinutes()))));
    }

    @Test
    @Tag("US-01.AC1")
    @Tag("US-01.S2")
    void badPasswordUnknownUserAndInactiveAccountGetTheSameAnswer() throws Exception {
        User inactive = newUser(Role.EMPLOYEE, "a-valid-password");
        inactive.deactivate();
        users.save(inactive);

        Map<?, ?> badPassword = refusal("auditor", "wrong-password");

        assertThat(refusal("nobody-here", "wrong-password")).isEqualTo(badPassword);
        assertThat(refusal(inactive.getUsername(), "a-valid-password")).isEqualTo(badPassword);
    }

    @Test
    @Tag("US-01.S2")
    void deactivationAppliesToATokenAlreadyIssued() throws Exception {
        User user = newUser(Role.AUDITOR, "a-valid-password");
        String token = token(user.getUsername(), "a-valid-password");
        withToken(token).andExpect(status().isOk());

        user = users.findById(user.getId()).orElseThrow();
        user.deactivate();
        users.save(user);

        assertUnauthorized(withToken(token));
    }

    @Test
    @Tag("US-01.AC2")
    void roleChangeAppliesToATokenAlreadyIssued() throws Exception {
        User user = newUser(Role.AUDITOR, "a-valid-password");
        String token = token(user.getUsername(), "a-valid-password");

        jdbc.update("update user_roles set role = 'EMPLOYEE' where user_id = ?", user.getId());

        assertForbidden(withToken(token));
    }

    @ParameterizedTest
    @Tag("US-01.AC2")
    @ValueSource(strings = {"admin", "manager", "employee", "finance1"})
    void rolesOtherThanAuditorAreForbiddenFromTheAuditTrail(String username) throws Exception {
        assertForbidden(withToken(token(username, seedPassword)));
    }

    @Test
    @Tag("US-01.AC2")
    void theRoleIsCheckedBeforeTheParameters() throws Exception {
        assertForbidden(mvc.perform(get(PROTECTED_PATH).param("size", "101")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("employee", seedPassword))));
        mvc.perform(get(PROTECTED_PATH).param("size", "101")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("auditor", seedPassword)))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @Tag("NFR-02")
    @CsvSource({"p, 72, 200", "p, 73, 400", "\u20ac, 24, 200", "\u20ac, 25, 400"})
    void passwordsAreLimitedToSeventyTwoBytes(String character, int repeats, int expectedStatus) throws Exception {
        String password = character.repeat(repeats);
        boolean accepted = expectedStatus == 200;
        User user = newUser(Role.EMPLOYEE, accepted ? password : "a-valid-password");

        ResultActions result = login(user.getUsername(), password).andExpect(status().is(expectedStatus));

        if (!accepted) {
            result.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
            assertThat(result.andReturn().getResponse().getContentAsString()).doesNotContain(password);
        }
    }

    @ParameterizedTest
    @Tag("NFR-02")
    @ValueSource(strings = {
            "{}",
            "{\"username\":\"auditor\"}",
            "{\"password\":\"x\"}",
            "{\"username\":\" \",\"password\":\"x\"}",
            "{\"username\":\"auditor\",\"password\":\"\"}",
            "{\"username\":\"123456789012345678901234567890123456789012345678901\",\"password\":\"x\"}",
            "not json"})
    void missingOrOverLongCredentialsAreBadRequests(String body) throws Exception {
        mvc.perform(post(TOKEN_PATH).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @Tag("NFR-05")
    void noSessionOrCookieIsCreated() throws Exception {
        MvcResult login = login("auditor", seedPassword).andReturn();
        MvcResult read = withToken(token("auditor", seedPassword)).andReturn();

        for (MvcResult result : new MvcResult[] {login, read}) {
            assertThat(result.getRequest().getSession(false)).isNull();
            assertThat(result.getResponse().getHeader(HttpHeaders.SET_COOKIE)).isNull();
        }
    }

    @Test
    @Tag("NFR-02")
    void passwordsAreStoredOnlyAsSaltedBcryptHashes() {
        User first = newUser(Role.EMPLOYEE, "the-same-password");
        User second = newUser(Role.EMPLOYEE, "the-same-password");

        assertThat(first.getPasswordHash()).startsWith("$2").doesNotContain("the-same-password")
                .isNotEqualTo(second.getPasswordHash());
        assertThat(passwordEncoder.matches("the-same-password", first.getPasswordHash())).isTrue();
    }

    private User newUser(Role role, String password) {
        return users.save(new User("auth-" + UUID.randomUUID(), passwordEncoder.encode(password), Set.of(role),
                null, null));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post(TOKEN_PATH).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", username, "password", password))));
    }

    private String token(String username, String password) throws Exception {
        String body = login(username, password).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString();
        return json.readTree(body).get("accessToken").asString();
    }

    /** The refusal body without the per-request correlation id. */
    private Map<?, ?> refusal(String username, String password) throws Exception {
        String body = assertUnauthorized(login(username, password)).andReturn().getResponse().getContentAsString();
        Map<?, ?> problem = json.readValue(body, Map.class);
        assertThat(problem.remove("correlationId")).isNotNull();
        return problem;
    }

    private ResultActions withToken(String token) throws Exception {
        return mvc.perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private JwtClaimsSet.Builder claimsFor(String username) {
        return JwtClaimsSet.builder()
                .subject(users.findByUsernameKey(username).orElseThrow().getId().toString());
    }

    private static String sign(JwtEncoder encoder, JwtClaimsSet.Builder claims) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }

    private static Instant inTenMinutes() {
        return Instant.now().plus(Duration.ofMinutes(10));
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static ResultActions assertUnauthorized(ResultActions result) throws Exception {
        return assertProblem(result, 401, "UNAUTHORIZED");
    }

    private static ResultActions assertForbidden(ResultActions result) throws Exception {
        return assertProblem(result, 403, "FORBIDDEN").andExpect(jsonPath("$.items").doesNotExist());
    }

    private static ResultActions assertProblem(ResultActions result, int expectedStatus, String code)
            throws Exception {
        return result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.correlationId").isNotEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
