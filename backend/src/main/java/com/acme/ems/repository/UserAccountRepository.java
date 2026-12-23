package com.acme.ems.repository;

import com.acme.ems.entity.UserAccount;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserAccountRepository extends Repository<UserAccount, Long> {

    Mono<UserAccount> save(UserAccount account);

    Mono<UserAccount> findById(Long id);

    Mono<UserAccount> findByUsername(String username);

    Mono<Boolean> existsByUsername(String username);

    /** Writes the name alone: saving the whole account could undo access removed at the same moment. */
    @Modifying
    @Query("UPDATE user_account SET full_name = :fullName WHERE username = :username")
    Mono<Integer> rename(String username, String fullName);

    Flux<UserAccount> findAllByOrderByCreatedAtDesc();
}
