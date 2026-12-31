package com.example.expense.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

@Tag("NFR-02")
class SigningKeysTest {

    private static final String THIRTY_TWO_BYTES = "0123456789abcdef0123456789abcdef";

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void aMissingKeyIsRefusedOutsideLocalAndTest(String configured) {
        assertThatIllegalStateException()
                .isThrownBy(() -> SigningKeys.resolve(configured, new MockEnvironment()))
                .withMessageContaining("APP_JWT_SIGNING_KEY");
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "test"})
    void developmentProfilesGenerateADifferentKeyEachTime(String profile) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);

        assertThat(SigningKeys.resolve("", environment).getEncoded())
                .hasSize(32)
                .isNotEqualTo(SigningKeys.resolve("", environment).getEncoded());
    }

    @Test
    void aSuppliedKeyIsUsed() {
        assertThat(SigningKeys.resolve(THIRTY_TWO_BYTES, new MockEnvironment()).getEncoded())
                .isEqualTo(THIRTY_TWO_BYTES.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void aShortKeyIsRefusedEvenInDevelopment() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");

        assertThatIllegalStateException()
                .isThrownBy(() -> SigningKeys.resolve(THIRTY_TWO_BYTES.substring(1), environment));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PT0S", "PT-1M"})
    void theTokenLifetimeMustBePositive(Duration lifetime) {
        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(null, lifetime));
    }

    @Test
    void theKeyIsNotPartOfTheTextForm() {
        assertThat(new JwtProperties(THIRTY_TWO_BYTES, Duration.ofMinutes(30)).toString())
                .doesNotContain(THIRTY_TWO_BYTES);
    }
}
