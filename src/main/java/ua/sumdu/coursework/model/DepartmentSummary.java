package ua.sumdu.coursework.model;

import java.math.BigDecimal;

/** Підрозділ із кількістю працівників та фондом заробітної плати. */
public record DepartmentSummary(Department department, int employeeCount, BigDecimal payroll) {
}
