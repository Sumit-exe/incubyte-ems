package com.acme.ems.controller;

import com.acme.ems.monitoring.RecentErrors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** Public, and therefore only a number: details stay in the log. */
@RestController
class StatusController {

    private final RecentErrors errors;

    StatusController(RecentErrors errors) {
        this.errors = errors;
    }

    @GetMapping("/api/status")
    Mono<Status> get() {
        return Mono.fromSupplier(() -> new Status(errors.count()));
    }

    record Status(int errorsInLastHour) {}
}
