package com.example.expense.security;

record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    /** Keeps the token out of framework debug logs. */
    @Override
    public String toString() {
        return "TokenResponse[expiresIn=" + expiresIn + "]";
    }
}
