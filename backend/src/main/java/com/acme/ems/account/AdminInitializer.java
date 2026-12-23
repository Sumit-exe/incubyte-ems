package com.acme.ems.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
class AdminInitializer implements ApplicationRunner {

    private final AccountService accounts;
    private final String username;
    private final String password;

    AdminInitializer(
            AccountService accounts,
            @Value("${app.security.hr-username}") String username,
            @Value("${app.security.hr-password}") String password) {
        this.accounts = accounts;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        accounts.ensureAdmin(username, password);
    }
}
