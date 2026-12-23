package com.acme.ems.service.impl;

import com.acme.ems.dto.request.LoginRequest;
import com.acme.ems.dto.request.RegisterRequest;
import com.acme.ems.dto.response.AccountResponse;
import com.acme.ems.dto.response.LoginResponse;
import com.acme.ems.entity.UserAccount;
import com.acme.ems.exception.FieldException;
import com.acme.ems.exception.SignInException;
import com.acme.ems.repository.UserAccountRepository;
import com.acme.ems.security.PasswordHasher;
import com.acme.ems.security.TokenService;
import com.acme.ems.service.AuthService;
import com.acme.ems.util.Timestamps;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
class AuthServiceImpl implements AuthService {

    /** BCrypt cannot use more than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserAccountRepository accounts;
    private final PasswordHasher passwords;
    private final TokenService tokens;
    private final Clock clock;

    AuthServiceImpl(UserAccountRepository accounts, PasswordHasher passwords, TokenService tokens, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    public Mono<AccountResponse> register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return Mono.error(new FieldException("password", "This password is too long."));
        }
        return accounts.existsByUsername(UserAccount.normalize(request.email()))
                .flatMap(taken -> taken
                        ? Mono.error(new FieldException("email", "An account with this email already exists."))
                        : passwords.hash(request.password()))
                .map(hash -> UserAccount.registered(
                        request.email(), request.fullName(), hash, Timestamps.now(clock)))
                .flatMap(accounts::save)
                .map(AccountResponse::from);
    }

    @Override
    public Mono<LoginResponse> login(LoginRequest request) {
        return accounts.findByUsername(UserAccount.normalize(request.username()))
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(account -> checkPassword(account, request.password()))
                .map(AuthServiceImpl::requireAccess)
                .map(account -> new LoginResponse(tokens.issue(account), AccountResponse.from(account)));
    }

    private Mono<UserAccount> checkPassword(Optional<UserAccount> account, String password) {
        Mono<Boolean> matches = account
                .map(found -> passwords.matches(password, found.passwordHash()))
                .orElseGet(() -> passwords.matchesNobody(password));
        return matches.filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(SignInException::wrongCredentials))
                .map(correct -> account.orElseThrow());
    }

    private static UserAccount requireAccess(UserAccount account) {
        return switch (account.status()) {
            case ACTIVE -> account;
            case PENDING -> throw SignInException.waitingForApproval();
            case REVOKED -> throw SignInException.accessRemoved();
        };
    }
}
