package com.example.expense.security;

import com.example.expense.common.ApiException;
import com.example.expense.common.ErrorCode;
import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Checks a password and issues a signed token whose subject is the user id. */
@Service
class TokenService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;
    private final Clock clock;
    /** Checked when the username is unknown, so that the response takes as long as a wrong password. */
    private final String unknownUserHash;

    TokenService(UserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
            JwtProperties properties, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.clock = clock;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Deliberately not {@code @Transactional}: the single read has its own transaction, and no database
     * connection is held while BCrypt runs.
     */
    TokenResponse issue(String username, String password) {
        Optional<User> user = users.findByUsernameKey(User.keyOf(username));
        boolean matches = passwordEncoder.matches(password,
                user.map(User::getPasswordHash).orElse(unknownUserHash));
        if (!matches || user.isEmpty() || !user.get().isActive()) {
            // One answer for every case, so that accounts and their state are not disclosed.
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Invalid username or password.");
        }
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(user.get().getId()))
                .issuedAt(now)
                .expiresAt(now.plus(properties.tokenLifetime()))
                .build();
        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(token, "Bearer", properties.tokenLifetime().toSeconds());
    }
}
