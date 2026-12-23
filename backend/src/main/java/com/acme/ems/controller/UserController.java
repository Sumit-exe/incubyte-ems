package com.acme.ems.controller;

import com.acme.ems.dto.request.AccessRequest;
import com.acme.ems.dto.response.AccountResponse;
import com.acme.ems.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Only the HR Manager reaches this; see SecurityConfig. */
@RestController
@RequestMapping("/api/users")
class UserController {

    private final AccountService accounts;

    UserController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    Flux<AccountResponse> list() {
        return accounts.list();
    }

    @PutMapping("/{id}/access")
    Mono<AccountResponse> setAccess(@PathVariable Long id, @Valid @RequestBody AccessRequest request) {
        return accounts.setAccess(id, request.allowed());
    }
}
