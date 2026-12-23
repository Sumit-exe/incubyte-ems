package com.acme.ems.employee;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface EmployeeRepository extends Repository<Employee, Long> {

    Employee save(Employee employee);

    boolean existsById(Long id);

    /** Locks the row, so two changes to one person are checked one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Employee e WHERE e.id = :id")
    Optional<Employee> findForUpdate(Long id);

    @Query("SELECT count(e) > 0 FROM Employee e WHERE e.employeeCode = :code AND (:exceptId IS NULL OR e.id <> :exceptId)")
    boolean isCodeTaken(String code, Long exceptId);

    @Query("SELECT count(e) > 0 FROM Employee e WHERE lower(e.email) = lower(:email) AND (:exceptId IS NULL OR e.id <> :exceptId)")
    boolean isEmailTaken(String email, Long exceptId);
}
