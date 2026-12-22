package com.acme.ems.salary;

import java.util.List;
import org.springframework.data.repository.Repository;

/** Deliberately offers no update or delete: salary history is append-only. */
public interface SalaryRecordRepository extends Repository<SalaryRecord, Long> {

    SalaryRecord save(SalaryRecord entry);

    List<SalaryRecord> findByEmployeeId(Long employeeId);
}
