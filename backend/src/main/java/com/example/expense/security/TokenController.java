package com.example.expense.security;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TokenController {

    static final String PATH = "/api/v1/auth/token";

    private final TokenService tokens;

    TokenController(TokenService tokens) {
        this.tokens = tokens;
    }

    @PostMapping(PATH)
    TokenResponse token(@Valid @RequestBody TokenRequest request) {
        return tokens.issue(request.username(), request.password());
    }
}
