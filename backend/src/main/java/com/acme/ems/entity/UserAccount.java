package com.acme.ems.entity;

import com.acme.ems.enums.AccountStatus;
import com.acme.ems.enums.Role;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("user_account")
public record UserAccount(
        @Id Long id, String username, String fullName, String passwordHash,
        Role role, AccountStatus status, Instant createdAt) {

    private static final String ADMIN_NAME = "HR Manager";

    /** Someone asking for access. They can do nothing until approved. */
    public static UserAccount registered(String email, String fullName, String passwordHash, Instant now) {
        return new UserAccount(
                null, normalize(email), fullName.strip(), passwordHash, Role.USER, AccountStatus.PENDING, now);
    }

    public static UserAccount admin(String username, String passwordHash, Instant now) {
        return new UserAccount(
                null, normalize(username), ADMIN_NAME, passwordHash, Role.ADMIN, AccountStatus.ACTIVE, now);
    }

    public static String normalize(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }

    public boolean hasAccess() {
        return status == AccountStatus.ACTIVE;
    }

    /** Used by Spring Data to return the generated id. */
    public UserAccount withId(Long id) {
        return new UserAccount(id, username, fullName, passwordHash, role, status, createdAt);
    }

    public UserAccount withStatus(AccountStatus status) {
        return new UserAccount(id, username, fullName, passwordHash, role, status, createdAt);
    }

    public UserAccount withPasswordHash(String passwordHash) {
        return new UserAccount(id, username, fullName, passwordHash, role, status, createdAt);
    }

    /** Leaves out the password hash, so it cannot end up in a log. */
    @Override
    public String toString() {
        return "UserAccount[id=%d, role=%s, status=%s]".formatted(id, role, status);
    }
}
