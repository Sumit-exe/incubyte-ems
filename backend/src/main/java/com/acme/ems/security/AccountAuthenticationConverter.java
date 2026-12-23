package com.acme.ems.security;

import com.acme.ems.entity.UserAccount;
import com.acme.ems.repository.UserAccountRepository;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Looks the account up on every request, so removing access works at once. */
@Component
public class AccountAuthenticationConverter implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

    private final UserAccountRepository accounts;

    AccountAuthenticationConverter(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public Mono<AbstractAuthenticationToken> convert(Jwt token) {
        return Mono.fromCallable(() -> Long.valueOf(token.getSubject()))
                .onErrorMap(NumberFormatException.class, e -> new InvalidBearerTokenException("Unknown account"))
                .flatMap(accounts::findById)
                .filter(UserAccount::hasAccess)
                .switchIfEmpty(Mono.error(
                        () -> new InvalidBearerTokenException("This account no longer has access")))
                .map(account -> authentication(token, account));
    }

    private static AbstractAuthenticationToken authentication(Jwt token, UserAccount account) {
        var role = new SimpleGrantedAuthority("ROLE_" + account.role().name());
        return new JwtAuthenticationToken(token, List.of(role), account.username());
    }
}
