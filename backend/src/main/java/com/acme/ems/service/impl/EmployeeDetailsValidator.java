package com.acme.ems.service.impl;

import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmployeeDetails;
import com.acme.ems.model.ReferenceData;
import com.acme.ems.model.TakenIdentifiers;
import com.acme.ems.repository.EmployeeDirectoryRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Checks that choices are on offer, and that the code and email belong to nobody else. */
@Component
class EmployeeDetailsValidator {

    private final EmployeeDirectoryRepository directory;

    EmployeeDetailsValidator(EmployeeDirectoryRepository directory) {
        this.directory = directory;
    }

    /** @param exceptId the employee being edited, or null when adding one */
    Mono<Void> validate(EmployeeDetails details, Long exceptId) {
        return Mono.fromRunnable(() -> checkChoices(details))
                .then(Mono.defer(() -> directory.findTaken(details.employeeCode(), details.email(), exceptId)))
                .doOnNext(EmployeeDetailsValidator::checkFree)
                .then();
    }

    private static void checkChoices(EmployeeDetails details) {
        if (!ReferenceData.ALL.hasCountry(details.countryCode())) {
            throw new FieldException("countryCode", "Choose a country from the list.");
        }
        if (!ReferenceData.ALL.departments().contains(details.department())) {
            throw new FieldException("department", "Choose a department from the list.");
        }
        if (!ReferenceData.ALL.levels().contains(details.level())) {
            throw new FieldException("level", "Choose a level from the list.");
        }
    }

    private static void checkFree(TakenIdentifiers taken) {
        if (taken.codeTaken()) {
            throw new FieldException("employeeCode", "Another employee already has this code.");
        }
        if (taken.emailTaken()) {
            throw new FieldException("email", "Another employee already has this email.");
        }
    }
}
