package com.acme.ems.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    record RegisterRequest(
            @NotBlank(message = "Enter your name.") @Size(max = 200, message = "This name is too long.")
            String fullName,
            @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "This email is too long.")
            String email,
            @NotNull(message = "Choose a password.")
            @Size(min = 10, message = "Use at least 10 characters.")
            String password) {
    }

    record LoginRequest(
            @NotBlank(message = "Enter your email.") String username,
            @NotBlank(message = "Enter your password.") String password) {
    }

    record LoginResponse(String token, AccountView user) {
    }

    private final AccountService accounts;
    private final TokenService tokens;

    AuthController(AccountService accounts, TokenService tokens) {
        this.accounts = accounts;
        this.tokens = tokens;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountView register(@Valid @RequestBody RegisterRequest request) {
        return AccountView.of(accounts.register(request.fullName(), request.email(), request.password()));
    }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        UserAccount account = accounts.signIn(request.username(), request.password());
        return new LoginResponse(tokens.issue(account), AccountView.of(account));
    }
}
