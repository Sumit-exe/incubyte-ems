package com.acme.ems.service.impl;

import com.acme.ems.dto.response.AccountResponse;
import com.acme.ems.entity.UserAccount;
import com.acme.ems.enums.AccountStatus;
import com.acme.ems.enums.Role;
import com.acme.ems.exception.FieldException;
import com.acme.ems.exception.NotFoundException;
import com.acme.ems.repository.UserAccountRepository;
import com.acme.ems.security.PasswordHasher;
import com.acme.ems.service.AccountService;
import com.acme.ems.util.Timestamps;
import java.time.Clock;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
class AccountServiceImpl implements AccountService {

    private final UserAccountRepository accounts;
    private final PasswordHasher passwords;
    private final Clock clock;

    AccountServiceImpl(UserAccountRepository accounts, PasswordHasher passwords, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.clock = clock;
    }

    @Override
    public Flux<AccountResponse> list() {
        return accounts.findAllByOrderByCreatedAtDesc().map(AccountResponse::from);
    }

    @Override
    public Mono<AccountResponse> setAccess(Long id, boolean allowed) {
        return accounts.findById(id)
                .switchIfEmpty(Mono.error(NotFoundException::account))
                .map(account -> withAccess(account, allowed))
                .flatMap(accounts::save)
                .map(AccountResponse::from);
    }

    @Override
    public Mono<AccountResponse> get(String username) {
        return accounts.findByUsername(username)
                .switchIfEmpty(Mono.error(NotFoundException::account))
                .map(AccountResponse::from);
    }

    @Override
    public Mono<AccountResponse> rename(String username, String fullName) {
        return accounts.rename(username, fullName.strip()).then(Mono.defer(() -> get(username)));
    }

    @Override
    public Mono<Void> ensureAdmin(String username, String password) {
        return accounts.findByUsername(UserAccount.normalize(username))
                .switchIfEmpty(Mono.defer(() -> createAdmin(username, password)))
                .flatMap(admin -> followPassword(admin, password))
                .then();
    }

    private Mono<UserAccount> createAdmin(String username, String password) {
        return passwords.hash(password)
                .map(hash -> UserAccount.admin(username, hash, Timestamps.now(clock)))
                .flatMap(accounts::save);
    }

    private Mono<UserAccount> followPassword(UserAccount admin, String password) {
        return passwords.matches(password, admin.passwordHash())
                .flatMap(unchanged -> unchanged
                        ? Mono.just(admin)
                        : passwords.hash(password).map(admin::withPasswordHash).flatMap(accounts::save));
    }

    private static UserAccount withAccess(UserAccount account, boolean allowed) {
        if (account.role() == Role.ADMIN) {
            throw new FieldException("allowed", "The HR Manager's own access cannot be changed.");
        }
        return account.withStatus(allowed ? AccountStatus.ACTIVE : AccountStatus.REVOKED);
    }
}
