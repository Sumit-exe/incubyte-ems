package com.acme.ems.enums;

import com.acme.ems.exception.FieldException;
import java.util.Arrays;

/** What the directory can be sorted by. Maps names to columns, so request text never reaches SQL. */
public enum EmployeeSort {
    CODE("code", "employee_code"),
    DEPARTMENT("department", "department"),
    HIRE_DATE("hireDate", "hire_date"),
    NAME("name", "full_name");

    private final String requestName;
    private final String column;

    EmployeeSort(String requestName, String column) {
        this.requestName = requestName;
        this.column = column;
    }

    public static EmployeeSort fromRequest(String name) {
        return Arrays.stream(values())
                .filter(sort -> sort.requestName.equals(name))
                .findFirst()
                .orElseThrow(() -> new FieldException("sort", "Sort by one of "
                        + Arrays.stream(values()).map(sort -> sort.requestName).toList()));
    }

    public String column() {
        return column;
    }
}
