package ua.sumdu.coursework.model;

import java.math.BigDecimal;

/** Умови пошуку працівників. Значення null означає, що умову не задано. */
public record EmployeeFilter(String name, Integer departmentId,
                             BigDecimal minSalary, BigDecimal maxSalary, SortOrder sortOrder) {

    public static EmployeeFilter all() {
        return new EmployeeFilter(null, null, null, null, SortOrder.BY_NAME);
    }
}
