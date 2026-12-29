package ua.sumdu.coursework.ui;

import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.Connection;
import java.util.prefs.Preferences;

import ua.sumdu.coursework.db.ConnectionManager;
import ua.sumdu.coursework.service.ValidationException;

/** Вікно входу: перевіряє з'єднання з базою перед відкриттям головного вікна. */
class LoginDialog extends Dialog<ConnectionManager> {

    // Запам'ятовуються лише назва бази та логін, пароль не зберігається
    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginDialog.class);

    private final TextField host = new TextField("db.tools.elearning.sumdu.edu.ua");
    private final TextField port = new TextField("55432");
    private final TextField database = new TextField(PREFS.get("database", ""));
    private final TextField user = new TextField(PREFS.get("user", ""));
    private final PasswordField password = new PasswordField();
    private ConnectionManager connections;

    LoginDialog() {
        host.setPrefWidth(260);
        setTitle("Підключення до бази даних");
        setHeaderText("Введіть дані для підключення до PostgreSQL");
        ButtonType connect = new ButtonType("Підключитися", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Вийти", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(connect, cancel);
        getDialogPane().setContent(Forms.grid(
                "Сервер", host, "Порт", port, "База даних", database,
                "Логін", user, "Пароль", password));

        // Якщо підключитися не вдалося, вікно залишається відкритим
        getDialogPane().lookupButton(connect).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                connections = tryConnect();
            } catch (Exception e) {
                Dialogs.error(e);
                event.consume();
            }
        });
        setResultConverter(button -> button == connect ? connections : null);
    }

    private ConnectionManager tryConnect() throws Exception {
        int portNumber;
        try {
            portNumber = Integer.parseInt(port.getText().trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Порт має бути цілим числом.");
        }
        ConnectionManager manager = new ConnectionManager(host.getText().trim(), portNumber,
                database.getText().trim(), user.getText().trim(), password.getText());
        try (Connection ignored = manager.getConnection()) {
            PREFS.put("database", database.getText().trim());
            PREFS.put("user", user.getText().trim());
            return manager;
        }
    }
}
