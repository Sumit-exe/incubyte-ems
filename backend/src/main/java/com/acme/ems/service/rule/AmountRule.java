package com.acme.ems.service.rule;

import com.acme.ems.exception.FieldException;
import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** Salaries are more than zero and exact to the cent. */
class AmountRule implements SalaryRule {

    private static final int MAX_DECIMALS = 2;

    @Override
    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        if (change.annualAmount().signum() <= 0) {
            throw new FieldException("annualAmount", "Salary must be more than zero.");
        }
        if (change.annualAmount().stripTrailingZeros().scale() > MAX_DECIMALS) {
            throw new FieldException("annualAmount", "Salary can have at most two decimal places.");
        }
    }
}
