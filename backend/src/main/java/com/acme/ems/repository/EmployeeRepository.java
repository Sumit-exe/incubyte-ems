package com.acme.ems.repository;

import com.acme.ems.entity.Employee;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.Repository;
import reactor.core.publisher.Mono;

/** Changes employees. Reading them with their pay is {@link EmployeeDirectoryRepository}'s job. */
public interface EmployeeRepository extends Repository<Employee, Long> {

    Mono<Employee> save(Employee employee);

    /** Locks the row until the transaction ends, so changes to one person are checked one at a time. */
    @Query("SELECT * FROM employee WHERE id = :id FOR UPDATE")
    Mono<Employee> findForUpdate(Long id);
}
