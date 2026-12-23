package com.acme.ems.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Hashing is slow on purpose, so it runs away from the threads that serve requests. */
@Component
public class PasswordHasher {

    private final PasswordEncoder encoder;
    private final String unknownAccountHash;

    PasswordHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.unknownAccountHash = encoder.encode("no account has this password");
    }

    public Mono<String> hash(String password) {
        return Mono.fromCallable(() -> encoder.encode(password)).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Boolean> matches(String password, String hash) {
        return Mono.fromCallable(() -> encoder.matches(password, hash)).subscribeOn(Schedulers.boundedElastic());
    }

    /** Takes as long as a real check, so response time does not reveal who has an account. */
    public Mono<Boolean> matchesNobody(String password) {
        return matches(password, unknownAccountHash).thenReturn(false);
    }
}
