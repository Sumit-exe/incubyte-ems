package com.acme.ems.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only the HR Manager reaches this; see {@link SecurityConfiguration}. */
@RestController
@RequestMapping("/api/users")
class UserController {

    record AccessRequest(@NotNull Boolean allowed) {
    }

    private final AccountService accounts;

    UserController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    List<AccountView> list() {
        return accounts.list().stream().map(AccountView::of).toList();
    }

    @PutMapping("/{id}/access")
    AccountView setAccess(@PathVariable Long id, @Valid @RequestBody AccessRequest request) {
        return AccountView.of(accounts.setAccess(id, request.allowed()));
    }
}
