package com.acme.ems.service.impl;

import com.acme.ems.dto.response.EmployeeResponse;
import com.acme.ems.model.ReferenceData;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

/**
 * The employee export: one row per person, with their pay today.
 *
 * <p>Dates and amounts are stored as such, so Excel can sort and add them up. Text is stored as text,
 * so a name that starts with "=" is never run as a formula.
 */
final class EmployeeWorkbook {

    private record Column(String title, double width) {
    }

    private static final List<Column> COLUMNS = List.of(
            new Column("Employee code", 15), new Column("Full name", 26), new Column("Email", 36),
            new Column("Country", 16), new Column("Department", 18), new Column("Job title", 24),
            new Column("Level", 8), new Column("Hire date", 13), new Column("Last day", 13),
            new Column("Yearly salary", 16), new Column("Currency", 10));

    private static final int HIRE_DATE = 7;
    private static final int LAST_DAY = 8;
    private static final int SALARY = 9;

    private EmployeeWorkbook() {
    }

    static byte[] write(List<EmployeeResponse> employees) {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(file, "ACME Salaries", null)) {
            Worksheet sheet = workbook.newWorksheet("Employees");
            writeHeader(sheet);
            for (int i = 0; i < employees.size(); i++) {
                writeRow(sheet, i + 1, employees.get(i));
            }
            int lastRow = Math.max(employees.size(), 1);
            sheet.range(1, HIRE_DATE, lastRow, LAST_DAY).style().format("dd mmm yyyy").set();
            sheet.range(1, SALARY, lastRow, SALARY).style().format("#,##0.00").set();
            sheet.setAutoFilter(0, 0, lastRow, COLUMNS.size() - 1);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return file.toByteArray();
    }

    /** Stays in view while scrolling. */
    private static void writeHeader(Worksheet sheet) {
        for (int i = 0; i < COLUMNS.size(); i++) {
            sheet.value(0, i, COLUMNS.get(i).title());
            sheet.width(i, COLUMNS.get(i).width());
        }
        sheet.range(0, 0, 0, COLUMNS.size() - 1).style().bold().fillColor("D9ECEC").set();
        sheet.freezePane(0, 1);
    }

    private static void writeRow(Worksheet sheet, int row, EmployeeResponse employee) {
        sheet.value(row, 0, employee.employeeCode());
        sheet.value(row, 1, employee.fullName());
        sheet.value(row, 2, employee.email());
        sheet.value(row, 3, ReferenceData.ALL.countryName(employee.countryCode()));
        sheet.value(row, 4, employee.department());
        sheet.value(row, 5, employee.jobTitle());
        sheet.value(row, 6, employee.level());
        sheet.value(row, HIRE_DATE, employee.hireDate());
        sheet.value(row, LAST_DAY, employee.terminationDate());
        sheet.value(row, SALARY, employee.annualAmount());
        sheet.value(row, 10, employee.currency());
    }
}
