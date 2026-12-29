package ua.sumdu.coursework.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import ua.sumdu.coursework.dao.DepartmentDao;
import ua.sumdu.coursework.dao.EmployeeDao;
import ua.sumdu.coursework.db.ConnectionManager;
import ua.sumdu.coursework.model.Department;
import ua.sumdu.coursework.model.DepartmentSummary;
import ua.sumdu.coursework.model.Employee;
import ua.sumdu.coursework.model.EmployeeFilter;

/** Експорт та імпорт підрозділів і працівників у форматі JSON. */
public class JsonService {

    /** Структура файла. */
    record CompanyData(List<DepartmentData> departments, List<EmployeeData> employees) {
    }

    record DepartmentData(Integer deptno, String dname, String loc) {
    }

    record EmployeeData(Integer empno, String ename, String job, Integer mgr, String hiredate,
                        BigDecimal sal, BigDecimal comm, Integer deptno) {
    }

    private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private final ConnectionManager connections;
    private final EmployeeDao employees = new EmployeeDao();
    private final DepartmentDao departments = new DepartmentDao();

    public JsonService(ConnectionManager connections) {
        this.connections = connections;
    }

    /** Записує всі дані у файл. Повертає кількість працівників. */
    public int exportTo(Path file) throws SQLException, IOException {
        CompanyData data;
        try (Connection connection = connections.getConnection()) {
            List<DepartmentData> departmentData = departments.findAll(connection).stream()
                    .map(DepartmentSummary::department)
                    .map(d -> new DepartmentData(d.id(), d.name(), d.location()))
                    .toList();
            List<EmployeeData> employeeData = employees.find(connection, EmployeeFilter.all()).stream()
                    .map(e -> new EmployeeData(e.id(), e.name(), e.job(), e.managerId(),
                            e.hireDate() == null ? null : e.hireDate().toString(),
                            e.salary(), e.commission(), e.departmentId()))
                    .toList();
            data = new CompanyData(departmentData, employeeData);
        }
        Files.writeString(file, gson.toJson(data), StandardCharsets.UTF_8);
        return data.employees().size();
    }

    /**
     * Читає файл і додає або оновлює записи в одній транзакції:
     * у разі будь-якої помилки база залишається без змін.
     */
    public int importFrom(Path file) throws SQLException, IOException {
        CompanyData data = parse(Files.readString(file, StandardCharsets.UTF_8));
        try (Connection connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                save(connection, data);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
        return data.employees().size();
    }

    CompanyData parse(String json) {
        try {
            CompanyData data = gson.fromJson(json, CompanyData.class);
            if (data == null || data.departments() == null || data.employees() == null) {
                throw new ValidationException(
                        "У файлі мають бути списки «departments» та «employees».");
            }
            return data;
        } catch (JsonParseException | NumberFormatException e) {
            throw new ValidationException("Файл не є коректним JSON потрібної структури.");
        }
    }

    /** Керівників призначають другим проходом, коли всі працівники вже є в таблиці. */
    private void save(Connection connection, CompanyData data) throws SQLException {
        for (DepartmentData d : data.departments()) {
            if (d == null) {
                throw new ValidationException("У списку підрозділів є порожній елемент.");
            }
            int id = Validator.requireNumber(d.deptno(), "deptno", 999);
            departments.upsert(connection,
                    CompanyService.check(new Department(id, d.dname(), d.loc())));
        }
        List<Employee> checked = new ArrayList<>();
        for (EmployeeData e : data.employees()) {
            if (e == null) {
                throw new ValidationException("У списку працівників є порожній елемент.");
            }
            int id = Validator.requireNumber(e.empno(), "empno", 9999);
            Employee employee = CompanyService.check(new Employee(id, e.ename(), e.job(), e.mgr(),
                    null, parseDate(e.hiredate()), e.sal(), e.comm(), e.deptno(), null));
            employees.upsert(connection, new Employee(id, employee.name(), employee.job(), null,
                    null, employee.hireDate(), employee.salary(), employee.commission(),
                    employee.departmentId(), null));
            checked.add(employee);
        }
        for (Employee employee : checked) {
            employees.setManager(connection, employee.id(), employee.managerId());
        }
    }

    private static LocalDate parseDate(String text) {
        try {
            return text == null ? null : LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Некоректна дата: " + text + " (потрібно РРРР-ММ-ДД).");
        }
    }
}
