package com.example.expense.security;

import com.example.expense.common.CurrentUser;
import java.util.Collection;
import java.util.Objects;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

/** An authenticated caller. The token itself is not kept. */
class CurrentUserAuthentication extends AbstractAuthenticationToken {

    private final CurrentUser user;

    CurrentUserAuthentication(CurrentUser user, Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.user = user;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public CurrentUser getPrincipal() {
        return user;
    }

    @Override
    public String getName() {
        return user.username();
    }

    @Override
    public boolean equals(Object other) {
        return super.equals(other) && Objects.equals(user, ((CurrentUserAuthentication) other).user);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), user);
    }
}
