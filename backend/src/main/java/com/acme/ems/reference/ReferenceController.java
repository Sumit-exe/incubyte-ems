package com.acme.ems.reference;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReferenceController {

    @GetMapping("/api/reference")
    ReferenceData get() {
        return ReferenceData.ALL;
    }
}
