package com.acme.ems.account;

import com.acme.ems.common.FieldException;
import com.acme.ems.common.NotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountService {

    /** BCrypt cannot use more than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String unknownUserHash;

    AccountService(UserAccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.unknownUserHash = passwords.encode("no account has this password");
    }

    @Transactional
    UserAccount register(String fullName, String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new FieldException("password", "This password is too long.");
        }
        if (accounts.existsByUsername(UserAccount.normalize(email))) {
            throw new FieldException("email", "An account with this email already exists.");
        }
        return accounts.save(UserAccount.registered(email, fullName, passwords.encode(password)));
    }

    /** Returns the account only if the password is right and access has been granted. */
    @Transactional(readOnly = true)
    UserAccount signIn(String username, String password) {
        UserAccount account = accounts.findByUsername(UserAccount.normalize(username)).orElse(null);
        // Hash even for unknown users, so response time does not reveal who has an account.
        boolean matches = passwords.matches(password, account == null ? unknownUserHash : account.getPasswordHash());
        if (account == null || !matches) {
            throw SignInException.wrongCredentials();
        }
        return switch (account.getStatus()) {
            case ACTIVE -> account;
            case PENDING -> throw SignInException.waitingForApproval();
            case REVOKED -> throw SignInException.accessRemoved();
        };
    }

    @Transactional(readOnly = true)
    List<UserAccount> list() {
        return accounts.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    UserAccount setAccess(Long id, boolean allowed) {
        UserAccount account = accounts.findById(id)
                .orElseThrow(() -> new NotFoundException("This account does not exist."));
        if (account.getRole() == Role.ADMIN) {
            throw new FieldException("allowed", "The HR Manager's own access cannot be changed.");
        }
        account.setStatus(allowed ? AccountStatus.ACTIVE : AccountStatus.REVOKED);
        return account;
    }

    /** Makes the configured HR Manager able to sign in, following any password change. */
    @Transactional
    void ensureAdmin(String username, String password) {
        accounts.findByUsername(UserAccount.normalize(username)).ifPresentOrElse(
                admin -> {
                    if (!passwords.matches(password, admin.getPasswordHash())) {
                        admin.setPasswordHash(passwords.encode(password));
                    }
                },
                () -> accounts.save(UserAccount.admin(username, passwords.encode(password))));
    }
}
