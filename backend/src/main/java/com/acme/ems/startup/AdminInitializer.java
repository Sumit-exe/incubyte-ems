package com.acme.ems.startup;

import com.acme.ems.config.SecurityProperties;
import com.acme.ems.service.AccountService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
class AdminInitializer implements ApplicationRunner {

    private final AccountService accounts;
    private final SecurityProperties security;

    AdminInitializer(AccountService accounts, SecurityProperties security) {
        this.accounts = accounts;
        this.security = security;
    }

    /** Waits for the result: this runs on the startup thread, and a failure must stop the start. */
    @Override
    public void run(ApplicationArguments args) {
        accounts.ensureAdmin(security.hrUsername(), security.hrPassword()).block();
    }
}
