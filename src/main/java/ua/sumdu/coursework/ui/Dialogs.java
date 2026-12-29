package ua.sumdu.coursework.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.sql.SQLException;

import ua.sumdu.coursework.service.ValidationException;

/** Повідомлення користувачу. */
final class Dialogs {

    private Dialogs() {
    }

    static void info(String message) {
        show(Alert.AlertType.INFORMATION, "Інформація", message);
    }

    static void error(Exception e) {
        show(Alert.AlertType.ERROR, "Помилка", describe(e));
    }

    static boolean confirm(String message) {
        ButtonType yes = new ButtonType("Так", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, "Підтвердження", message);
        alert.getButtonTypes().setAll(yes, no);
        return alert.showAndWait().filter(button -> button == yes).isPresent();
    }

    private static void show(Alert.AlertType type, String title, String message) {
        create(type, title, message).showAndWait();
    }

    private static Alert create(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert;
    }

    /** Перетворює виняток на зрозумілий текст (за кодом помилки PostgreSQL). */
    static String describe(Exception e) {
        if (e instanceof ValidationException) {
            return e.getMessage();
        }
        if (e instanceof IOException) {
            return "Помилка роботи з файлом: " + e.getMessage();
        }
        if (e instanceof SQLException sql && sql.getSQLState() != null) {
            return switch (sql.getSQLState()) {
                case "23505" -> "Такий запис уже існує.";
                case "23503" -> "Операцію неможливо виконати: у підрозділі є працівники.";
                case "28P01", "28000" -> "Неправильний логін або пароль.";
                case "22001", "22003" -> "Значення не вміщується в поле бази даних.";
                case "42501" -> "Недостатньо прав для цієї операції.";
                case "3D000" -> "Такої бази даних не існує.";
                case "08001", "08006" -> "Немає зв'язку з сервером PostgreSQL.";
                case "42P01" -> "У базі немає таблиць dept та emp.";
                default -> "Помилка бази даних: " + sql.getMessage();
            };
        }
        return "Неочікувана помилка: " + e.getMessage();
    }
}
