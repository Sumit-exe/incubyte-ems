package com.acme.ems.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @NotBlank(message = "Enter your name.") @Size(max = 200, message = "This name is too long.")
        String fullName) {
}
