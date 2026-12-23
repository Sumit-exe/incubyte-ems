package com.acme.ems.account;

import java.time.Instant;

/** What the API shows of an account: never the password hash. */
record AccountView(
        Long id, String username, String fullName, Role role, AccountStatus status, Instant createdAt) {

    static AccountView of(UserAccount account) {
        return new AccountView(account.getId(), account.getUsername(), account.getFullName(),
                account.getRole(), account.getStatus(), account.getCreatedAt());
    }
}
