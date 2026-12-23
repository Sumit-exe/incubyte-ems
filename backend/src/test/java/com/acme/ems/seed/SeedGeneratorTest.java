package com.acme.ems.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.ems.reference.ReferenceData;
import com.acme.ems.reference.ReferenceData.Country;
import com.acme.ems.salary.EmploymentPeriod;
import com.acme.ems.salary.SalaryChange;
import com.acme.ems.salary.SalaryHistory;
import com.acme.ems.salary.SalaryRecord;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedGeneratorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final int COUNT = 10_000;

    private static final List<SeedEmployee> EMPLOYEES = new SeedGenerator(TODAY).generate(COUNT);

    @Test
    void generatesTheSamePeopleEveryTime() {
        assertThat(new SeedGenerator(TODAY).generate(COUNT)).isEqualTo(EMPLOYEES);
    }

    @Test
    void givesEveryoneAUniqueCodeAndEmail() {
        assertThat(EMPLOYEES).hasSize(COUNT);
        assertThat(EMPLOYEES).extracting(SeedEmployee::code).doesNotHaveDuplicates();
        assertThat(EMPLOYEES).extracting(SeedEmployee::email).doesNotHaveDuplicates();
    }

    @Test
    void everySalaryHistoryFollowsTheSalaryRules() {
        for (SeedEmployee employee : EMPLOYEES) {
            EmploymentPeriod period = new EmploymentPeriod(employee.hireDate(), employee.terminationDate());
            List<SalaryRecord> saved = new ArrayList<>();
            for (SalaryChange salary : employee.salaries()) {
                new SalaryHistory(saved).checkCanAdd(salary, period);
                saved.add(new SalaryRecord(1L, salary, "seed"));
            }
        }
    }

    @Test
    void usesOnlyChoicesTheFormsOffer() {
        ReferenceData offered = ReferenceData.ALL;
        assertThat(EMPLOYEES).allSatisfy(employee -> {
            assertThat(offered.departments()).contains(employee.department());
            assertThat(offered.levels()).contains(employee.level());
            String localCurrency = offered.countries().stream()
                    .filter(country -> country.code().equals(employee.countryCode()))
                    .map(Country::currency)
                    .findFirst().orElseThrow();
            assertThat(employee.salaries()).extracting(SalaryChange::currency).containsOnly(localCurrency);
        });
    }

    @Test
    void nobodyIsHiredOrLeavesInTheFuture() {
        assertThat(EMPLOYEES).allSatisfy(employee -> {
            assertThat(employee.hireDate()).isBeforeOrEqualTo(TODAY);
            if (employee.terminationDate() != null) {
                assertThat(employee.terminationDate()).isBeforeOrEqualTo(TODAY);
            }
        });
    }

    @Test
    void onlyThePlantedGroupHasGone18MonthsWithoutAChange() {
        LocalDate cutoff = TODAY.minusMonths(18);

        for (int number = 1; number <= COUNT; number++) {
            boolean stale = EMPLOYEES.get(number - 1).salaries().getLast().effectiveDate().isBefore(cutoff);
            assertThat(stale).as("employee %d", number).isEqualTo(SeedGenerator.isLongUnchanged(number));
        }
    }
}
