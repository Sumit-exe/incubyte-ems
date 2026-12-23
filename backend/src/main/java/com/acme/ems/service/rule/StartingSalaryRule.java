package com.acme.ems.service.rule;

import com.acme.ems.enums.SalaryReason;
import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** The first entry is the salary someone was hired on. */
class StartingSalaryRule implements SalaryRule {

    @Override
    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        if (!history.isEmpty()) {
            return;
        }
        if (change.reason() != SalaryReason.HIRE) {
            throw new FieldException("reason", "The first salary entry must have the reason Hire.");
        }
        if (!change.effectiveDate().equals(employment.firstDay())) {
            throw new FieldException("effectiveDate", "The starting salary must take effect on the hire date.");
        }
    }
}
