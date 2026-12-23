package com.acme.ems.service.rule;

import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.ReferenceData;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** Dashboard totals need an exchange rate for every currency in use. */
class SupportedCurrencyRule implements SalaryRule {

    @Override
    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        if (!ReferenceData.ALL.currencies().contains(change.currency())) {
            throw new FieldException("currency", "Choose a currency from the list.");
        }
    }
}
