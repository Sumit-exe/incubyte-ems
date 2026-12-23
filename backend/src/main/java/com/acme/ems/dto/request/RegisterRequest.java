package com.acme.ems.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your name.") @Size(max = 200, message = "This name is too long.")
        String fullName,
        @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email address.")
        @Size(max = 254, message = "This email is too long.")
        String email,
        @NotNull(message = "Choose a password.")
        @Size(min = 10, message = "Use at least 10 characters.")
        String password) {
}
