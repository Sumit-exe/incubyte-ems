package com.acme.ems.repository;

import com.acme.ems.entity.SalaryRecord;
import java.time.LocalDate;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Deliberately offers no update or delete: salary history is append-only. */
public interface SalaryRecordRepository extends Repository<SalaryRecord, Long> {

    Mono<SalaryRecord> save(SalaryRecord entry);

    Flux<SalaryRecord> findByEmployeeId(Long employeeId);

    @Query("SELECT max(effective_date) FROM salary_record WHERE employee_id = :employeeId")
    Mono<LocalDate> findLatestEffectiveDate(Long employeeId);
}
