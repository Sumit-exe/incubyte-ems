package com.acme.ems.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Locale;
import org.hibernate.annotations.CreationTimestamp;

@Entity
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;
    private String fullName;
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    @CreationTimestamp
    private Instant createdAt;

    protected UserAccount() {
        // for JPA
    }

    private UserAccount(String username, String fullName, String passwordHash, Role role, AccountStatus status) {
        this.username = normalize(username);
        this.fullName = fullName.strip();
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
    }

    static UserAccount registered(String email, String fullName, String passwordHash) {
        return new UserAccount(email, fullName, passwordHash, Role.USER, AccountStatus.PENDING);
    }

    static UserAccount admin(String username, String passwordHash) {
        return new UserAccount(username, "HR Manager", passwordHash, Role.ADMIN, AccountStatus.ACTIVE);
    }

    static String normalize(String username) {
        return username.strip().toLowerCase(Locale.ROOT);
    }

    boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    void setStatus(AccountStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
