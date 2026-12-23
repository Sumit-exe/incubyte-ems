package com.acme.ems.controller;

import com.acme.ems.model.ReferenceData;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
class ReferenceController {

    @GetMapping("/api/reference")
    Mono<ReferenceData> get() {
        return Mono.just(ReferenceData.ALL);
    }
}
