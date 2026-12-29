package ua.sumdu.coursework.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Створює з'єднання з PostgreSQL за даними, введеними користувачем. */
public class ConnectionManager {

    private final String url;
    private final String user;
    private final String password;

    public ConnectionManager(String host, int port, String database, String user, String password) {
        boolean local = host.equals("localhost") || host.equals("127.0.0.1");
        // Віддалений сервер закладу приймає лише захищені (TLS) з'єднання
        this.url = "jdbc:postgresql://" + host + ":" + port + "/" + database
                + "?connectTimeout=10" + (local ? "" : "&sslmode=require");
        this.user = user;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
