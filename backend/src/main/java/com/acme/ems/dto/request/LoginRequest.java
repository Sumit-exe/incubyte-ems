package com.acme.ems.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Enter your email.") String username,
        @NotBlank(message = "Enter your password.") String password) {
}
