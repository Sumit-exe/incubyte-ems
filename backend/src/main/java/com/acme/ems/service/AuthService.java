package com.acme.ems.service;

import com.acme.ems.dto.request.LoginRequest;
import com.acme.ems.dto.request.RegisterRequest;
import com.acme.ems.dto.response.AccountResponse;
import com.acme.ems.dto.response.LoginResponse;
import reactor.core.publisher.Mono;

/** Asking for an account and signing in to it. */
public interface AuthService {

    Mono<AccountResponse> register(RegisterRequest request);

    /** Gives a token only if the password is right and access has been granted. */
    Mono<LoginResponse> login(LoginRequest request);
}
