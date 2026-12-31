package com.example.expense.security;

import com.example.expense.common.MaxUtf8Bytes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

record TokenRequest(
        @NotBlank @Size(max = 50) String username,
        @NotEmpty @MaxUtf8Bytes(MaxUtf8Bytes.PASSWORD) String password) {

    /** Keeps the password out of framework debug logs. */
    @Override
    public String toString() {
        return "TokenRequest[username=" + username + "]";
    }
}
