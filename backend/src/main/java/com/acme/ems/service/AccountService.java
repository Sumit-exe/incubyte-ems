package com.acme.ems.service;

import com.acme.ems.dto.response.AccountResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Who has access, and each person's own account. */
public interface AccountService {

    /** Newest first. */
    Flux<AccountResponse> list();

    Mono<AccountResponse> setAccess(Long id, boolean allowed);

    Mono<AccountResponse> get(String username);

    Mono<AccountResponse> rename(String username, String fullName);

    /** Makes the configured HR Manager able to sign in, following any password change. */
    Mono<Void> ensureAdmin(String username, String password);
}
