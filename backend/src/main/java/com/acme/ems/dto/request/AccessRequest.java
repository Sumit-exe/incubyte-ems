package com.acme.ems.dto.request;

import jakarta.validation.constraints.NotNull;

public record AccessRequest(@NotNull(message = "Choose whether to allow access.") Boolean allowed) {
}
