package ua.sumdu.coursework.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import ua.sumdu.coursework.model.Employee;
import ua.sumdu.coursework.model.EmployeeFilter;

/** SQL-операції з таблицею emp. */
public class EmployeeDao {

    private static final String SELECT = """
            SELECT e.empno, e.ename, e.job, e.mgr, m.ename AS manager_name,
                   e.hiredate, e.sal, e.comm, e.deptno, d.dname
            FROM emp e
            LEFT JOIN emp m ON m.empno = e.mgr
            LEFT JOIN dept d ON d.deptno = e.deptno
            """;

    private static final String INSERT =
            "INSERT INTO emp (ename, job, mgr, hiredate, sal, comm, deptno, empno) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    public List<Employee> find(Connection connection, EmployeeFilter filter) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
        List<Object> parameters = new ArrayList<>();

        if (filter.name() != null && !filter.name().isBlank()) {
            sql.append(" AND e.ename ILIKE ?");
            parameters.add("%" + escapeLike(filter.name().trim()) + "%");
        }
        if (filter.departmentId() != null) {
            sql.append(" AND e.deptno = ?");
            parameters.add(filter.departmentId());
        }
        if (filter.minSalary() != null) {
            sql.append(" AND e.sal >= ?");
            parameters.add(filter.minSalary());
        }
        if (filter.maxSalary() != null) {
            sql.append(" AND e.sal <= ?");
            parameters.add(filter.maxSalary());
        }
        sql.append(" ORDER BY ").append(filter.sortOrder().sql());

        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<Employee> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(map(rows));
                }
                return result;
            }
        }
    }

    /** Наступний вільний номер: у таблиці emp немає автонумерації. */
    public int nextId(Connection connection) throws SQLException {
        String sql = "SELECT COALESCE(MAX(empno), 0) + 1 FROM emp";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1);
        }
    }

    public void insert(Connection connection, Employee employee) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            bind(statement, employee);
            statement.executeUpdate();
        }
    }

    public int update(Connection connection, Employee employee) throws SQLException {
        String sql = "UPDATE emp SET ename = ?, job = ?, mgr = ?, hiredate = ?, "
                + "sal = ?, comm = ?, deptno = ? WHERE empno = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, employee);
            return statement.executeUpdate();
        }
    }

    /** Додає працівника або оновлює того, хто має такий самий номер. */
    public void upsert(Connection connection, Employee employee) throws SQLException {
        String sql = INSERT + " ON CONFLICT (empno) DO UPDATE SET ename = EXCLUDED.ename, "
                + "job = EXCLUDED.job, mgr = EXCLUDED.mgr, hiredate = EXCLUDED.hiredate, "
                + "sal = EXCLUDED.sal, comm = EXCLUDED.comm, deptno = EXCLUDED.deptno";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, employee);
            statement.executeUpdate();
        }
    }

    public void setManager(Connection connection, int employeeId, Integer managerId)
            throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("UPDATE emp SET mgr = ? WHERE empno = ?")) {
            statement.setObject(1, managerId, Types.INTEGER);
            statement.setInt(2, employeeId);
            statement.executeUpdate();
        }
    }

    public int transfer(Connection connection, int employeeId, int departmentId) throws SQLException {
        String sql = "UPDATE emp SET deptno = ? WHERE empno = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, departmentId);
            statement.setInt(2, employeeId);
            return statement.executeUpdate();
        }
    }

    /**
     * Передає підлеглих керівникові того, кого видаляють. Без цього зовнішній ключ
     * mgr з ON DELETE CASCADE видалив би і всіх підлеглих.
     */
    public void reassignSubordinates(Connection connection, int managerId) throws SQLException {
        String sql = "UPDATE emp SET mgr = NULLIF((SELECT mgr FROM emp WHERE empno = ?), ?) "
                + "WHERE mgr = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, managerId);
            statement.setInt(2, managerId);
            statement.setInt(3, managerId);
            statement.executeUpdate();
        }
    }

    public int delete(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM emp WHERE empno = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    /** Екранує службові символи LIKE, щоб вони шукалися як звичайний текст. */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static void bind(PreparedStatement statement, Employee employee) throws SQLException {
        statement.setString(1, employee.name());
        statement.setString(2, employee.job());
        statement.setObject(3, employee.managerId(), Types.INTEGER);
        statement.setDate(4, employee.hireDate() == null ? null : Date.valueOf(employee.hireDate()));
        statement.setBigDecimal(5, employee.salary());
        statement.setBigDecimal(6, employee.commission());
        statement.setObject(7, employee.departmentId(), Types.INTEGER);
        statement.setInt(8, employee.id());
    }

    private static Employee map(ResultSet rows) throws SQLException {
        Date hired = rows.getDate("hiredate");
        return new Employee(
                rows.getInt("empno"),
                rows.getString("ename"),
                rows.getString("job"),
                optionalInt(rows, "mgr"),
                rows.getString("manager_name"),
                hired == null ? null : hired.toLocalDate(),
                rows.getBigDecimal("sal"),
                rows.getBigDecimal("comm"),
                optionalInt(rows, "deptno"),
                rows.getString("dname"));
    }

    private static Integer optionalInt(ResultSet rows, String column) throws SQLException {
        int value = rows.getInt(column);
        return rows.wasNull() ? null : value;
    }
}
