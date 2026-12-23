package com.acme.ems.service.rule;

import com.acme.ems.model.EmploymentPeriod;
import com.acme.ems.model.SalaryChange;
import com.acme.ems.model.SalaryHistory;
import java.util.List;
import org.springframework.stereotype.Component;

/** Every rule for adding a salary entry. The first one broken is reported. */
@Component
public class SalaryRules {

    private final List<SalaryRule> rules = List.of(
            new SupportedCurrencyRule(),
            new AmountRule(),
            new WithinEmploymentRule(),
            new StartingSalaryRule(),
            new LaterEntryRule());

    public void check(SalaryChange change, SalaryHistory history, EmploymentPeriod employment) {
        rules.forEach(rule -> rule.check(change, history, employment));
    }
}
