package ua.sumdu.coursework.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ua.sumdu.coursework.model.Department;
import ua.sumdu.coursework.model.DepartmentSummary;

/** SQL-операції з таблицею department. */
public class DepartmentDao {

    public List<DepartmentSummary> findAll(Connection connection) throws SQLException {
        String sql = """
                SELECT d.deptno, d.dname, d.loc,
                       COUNT(e.empno) AS employee_count,
                       COALESCE(SUM(e.sal), 0) AS payroll
                FROM dept d
                LEFT JOIN emp e ON e.deptno = d.deptno
                GROUP BY d.deptno, d.dname, d.loc
                ORDER BY d.deptno
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<DepartmentSummary> result = new ArrayList<>();
            while (rows.next()) {
                Department department = new Department(
                        rows.getInt("deptno"), rows.getString("dname"), rows.getString("loc"));
                result.add(new DepartmentSummary(
                        department, rows.getInt("employee_count"), rows.getBigDecimal("payroll")));
            }
            return result;
        }
    }

    public void insert(Connection connection, Department department) throws SQLException {
        String sql = "INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, department.id());
            statement.setString(2, department.name());
            statement.setString(3, department.location());
            statement.executeUpdate();
        }
    }

    public int update(Connection connection, Department department) throws SQLException {
        String sql = "UPDATE dept SET dname = ?, loc = ? WHERE deptno = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, department.name());
            statement.setString(2, department.location());
            statement.setInt(3, department.id());
            return statement.executeUpdate();
        }
    }

    public int delete(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM dept WHERE deptno = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    /** Додає підрозділ або оновлює наявний з таким самим номером. */
    public void upsert(Connection connection, Department department) throws SQLException {
        String sql = "INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?) "
                + "ON CONFLICT (deptno) DO UPDATE SET dname = EXCLUDED.dname, loc = EXCLUDED.loc";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, department.id());
            statement.setString(2, department.name());
            statement.setString(3, department.location());
            statement.executeUpdate();
        }
    }
}
