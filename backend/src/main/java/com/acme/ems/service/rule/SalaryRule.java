package com.acme.ems.service.rule;

import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;

/** One condition a new salary entry must meet. Throws FieldException if it does not. */
@FunctionalInterface
interface SalaryRule {

    void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment);
}
