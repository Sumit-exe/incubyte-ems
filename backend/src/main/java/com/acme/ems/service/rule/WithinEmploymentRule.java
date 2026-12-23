package com.acme.ems.service.rule;

import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** Nobody is paid before they start or after they leave. */
class WithinEmploymentRule implements SalaryRule {

    @Override
    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        if (!employment.includes(change.effectiveDate())) {
            throw new FieldException("effectiveDate", "The date must fall within the person's employment.");
        }
    }
}
