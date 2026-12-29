package ua.sumdu.coursework.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Працівник (рядок таблиці emp). Поля, які в базі можуть бути порожніми, дорівнюють null. */
public record Employee(int id, String name, String job, Integer managerId, String managerName,
                       LocalDate hireDate, BigDecimal salary, BigDecimal commission,
                       Integer departmentId, String departmentName) {
}
