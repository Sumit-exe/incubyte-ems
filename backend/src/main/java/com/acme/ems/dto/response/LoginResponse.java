package com.acme.ems.dto.response;

public record LoginResponse(String token, AccountResponse user) {
}
