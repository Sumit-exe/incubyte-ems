package com.acme.ems.controller;

import com.acme.ems.dto.request.ProfileRequest;
import com.acme.ems.dto.response.AccountResponse;
import com.acme.ems.service.AccountService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** The account of whoever is signed in. The token decides whose, so nobody can ask for another. */
@RestController
@RequestMapping("/api/profile")
class ProfileController {

    private final AccountService accounts;

    ProfileController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    Mono<AccountResponse> get(Principal user) {
        return accounts.get(user.getName());
    }

    @PutMapping
    Mono<AccountResponse> rename(@Valid @RequestBody ProfileRequest request, Principal user) {
        return accounts.rename(user.getName(), request.fullName());
    }
}
