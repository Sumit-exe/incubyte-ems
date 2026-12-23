package com.acme.ems.service.rule;

import com.acme.ems.enums.SalaryReason;
import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** After the first entry, only a correction may share a date with another entry. */
class LaterEntryRule implements SalaryRule {

    @Override
    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        if (history.isEmpty()) {
            return;
        }
        if (change.reason() == SalaryReason.HIRE) {
            throw new FieldException("reason", "This person already has a starting salary.");
        }
        boolean correction = change.reason() == SalaryReason.CORRECTION;
        boolean dateTaken = history.hasEntryOn(change.effectiveDate());
        if (correction && !dateTaken) {
            throw new FieldException("effectiveDate", "There is no salary entry on this date to correct.");
        }
        if (!correction && dateTaken) {
            throw new FieldException("effectiveDate",
                    "A salary entry already exists on this date. Use the reason Correction to replace it.");
        }
    }
}
