package com.acme.ems.dto.response;

import com.acme.ems.entity.UserAccount;
import com.acme.ems.enums.AccountStatus;
import com.acme.ems.enums.Role;
import java.time.Instant;

/** What the API shows of an account: never the password hash. */
public record AccountResponse(
        Long id, String username, String fullName, Role role, AccountStatus status, Instant createdAt) {

    public static AccountResponse from(UserAccount account) {
        return new AccountResponse(account.id(), account.username(), account.fullName(),
                account.role(), account.status(), account.createdAt());
    }
}
