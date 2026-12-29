package ua.sumdu.coursework.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import ua.sumdu.coursework.dao.DepartmentDao;
import ua.sumdu.coursework.dao.EmployeeDao;
import ua.sumdu.coursework.db.ConnectionManager;
import ua.sumdu.coursework.model.Department;
import ua.sumdu.coursework.model.DepartmentSummary;
import ua.sumdu.coursework.model.Employee;
import ua.sumdu.coursework.model.EmployeeFilter;

/** Прикладна логіка: перевіряє дані та керує з'єднаннями і транзакціями. */
public class CompanyService {

    private final ConnectionManager connections;
    private final EmployeeDao employees = new EmployeeDao();
    private final DepartmentDao departments = new DepartmentDao();

    public CompanyService(ConnectionManager connections) {
        this.connections = connections;
    }

    public List<Employee> findEmployees(EmployeeFilter filter) throws SQLException {
        Validator.requireRange(filter.minSalary(), filter.maxSalary());
        try (Connection connection = connections.getConnection()) {
            return employees.find(connection, filter);
        }
    }

    public List<DepartmentSummary> findDepartments() throws SQLException {
        try (Connection connection = connections.getConnection()) {
            return departments.findAll(connection);
        }
    }

    public int nextEmployeeId() throws SQLException {
        try (Connection connection = connections.getConnection()) {
            return employees.nextId(connection);
        }
    }

    public void saveEmployee(Employee employee, boolean isNew) throws SQLException {
        Employee checked = check(employee);
        try (Connection connection = connections.getConnection()) {
            if (isNew) {
                employees.insert(connection, checked);
            } else {
                requireChanged(employees.update(connection, checked));
            }
        }
    }

    /** Видаляє працівника, не зачіпаючи його підлеглих. Обидві зміни в одній транзакції. */
    public void deleteEmployee(int id) throws SQLException {
        try (Connection connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                employees.reassignSubordinates(connection, id);
                requireChanged(employees.delete(connection, id));
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void transferEmployee(Employee employee, Department target) throws SQLException {
        if (target == null) {
            throw new ValidationException("Виберіть новий підрозділ.");
        }
        if (employee.departmentId() != null && employee.departmentId() == target.id()) {
            throw new ValidationException("Працівник уже працює в цьому підрозділі.");
        }
        checkAssignable(target.id());
        try (Connection connection = connections.getConnection()) {
            requireChanged(employees.transfer(connection, employee.id(), target.id()));
        }
    }

    public void saveDepartment(Department department, boolean isNew) throws SQLException {
        Department checked = check(department);
        try (Connection connection = connections.getConnection()) {
            if (isNew) {
                departments.insert(connection, checked);
            } else {
                requireChanged(departments.update(connection, checked));
            }
        }
    }

    public void deleteDepartment(int id) throws SQLException {
        try (Connection connection = connections.getConnection()) {
            requireChanged(departments.delete(connection, id));
        }
    }

    static Department check(Department d) {
        return new Department(
                Validator.requireNumber(d.id(), "Номер підрозділу", 999),
                Validator.requireText(d.name(), "Назва", 14),
                Validator.optionalText(d.location(), "Розташування", 13));
    }

    static Employee check(Employee e) {
        if (e.departmentId() != null) {
            checkAssignable(e.departmentId());
        }
        if (e.managerId() != null && e.managerId() == e.id()) {
            throw new ValidationException("Працівник не може бути власним керівником.");
        }
        String job = Validator.optionalText(e.job(), "Посада", 9);
        return new Employee(
                Validator.requireNumber(e.id(), "Номер працівника", 9999),
                Validator.requireName(e.name()),
                job.isEmpty() ? null : job,
                e.managerId(), e.managerName(),
                Validator.checkHireDate(e.hireDate()),
                Validator.checkMoney(e.salary(), "Зарплата"),
                Validator.checkMoney(e.commission(), "Комісійні"),
                e.departmentId(), e.departmentName());
    }

    /** Стовпець emp.deptno має тип NUMERIC(2,0), а dept.deptno - NUMERIC(3,0). */
    private static void checkAssignable(int departmentId) {
        if (departmentId > 99) {
            throw new ValidationException("У підрозділ № " + departmentId + " не можна призначити "
                    + "працівника: поле emp.deptno вміщує лише двозначні номери.");
        }
    }

    private static void requireChanged(int rows) {
        if (rows == 0) {
            throw new ValidationException("Запис не знайдено. Можливо, його вже видалено.");
        }
    }

}
