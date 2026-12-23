package com.acme.ems.repository;

import com.acme.ems.entity.UserAccount;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserAccountRepository extends Repository<UserAccount, Long> {

    Mono<UserAccount> save(UserAccount account);

    Mono<UserAccount> findById(Long id);

    Mono<UserAccount> findByUsername(String username);

    Mono<Boolean> existsByUsername(String username);

    Flux<UserAccount> findAllByOrderByCreatedAtDesc();
}
