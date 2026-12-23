package com.acme.ems.service;

import com.acme.ems.dto.response.AccountResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Deciding who has access. */
public interface AccountService {

    /** Newest first. */
    Flux<AccountResponse> list();

    Mono<AccountResponse> setAccess(Long id, boolean allowed);

    /** Makes the configured HR Manager able to sign in, following any password change. */
    Mono<Void> ensureAdmin(String username, String password);
}
