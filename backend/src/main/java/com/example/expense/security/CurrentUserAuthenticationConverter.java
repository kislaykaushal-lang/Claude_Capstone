package com.example.expense.security;

import com.example.expense.common.CurrentUser;
import com.example.expense.org.User;
import com.example.expense.org.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Turns a verified token into the caller. The user is loaded on every request, so deactivation and
 * role changes apply immediately; nothing in the token is trusted for authorization.
 */
@Component
class CurrentUserAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Pattern USER_ID = Pattern.compile("\\d{1,18}");

    private final UserRepository users;

    CurrentUserAuthenticationConverter(UserRepository users) {
        this.users = users;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = Optional.ofNullable(jwt.getSubject())
                .filter(subject -> USER_ID.matcher(subject).matches())
                .flatMap(subject -> users.findById(Long.parseLong(subject)))
                .filter(User::isActive)
                .orElseThrow(() -> new InvalidBearerTokenException("The token does not name an active user."));
        CurrentUser currentUser = new CurrentUser(user.getId(), user.getUsername(), user.getRoles());
        List<SimpleGrantedAuthority> authorities = currentUser.roles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList();
        return new CurrentUserAuthentication(currentUser, authorities);
    }
}
