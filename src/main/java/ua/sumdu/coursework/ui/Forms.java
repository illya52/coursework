package ua.sumdu.coursework.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

/** Спільні елементи для форм введення. */
final class Forms {

    @FunctionalInterface
    interface Action {
        void run() throws Exception;
    }

    private Forms() {
    }

    /** Таблиця з пар «підпис - поле». */
    static GridPane grid(Object... pairs) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        for (int i = 0; i < pairs.length; i += 2) {
            grid.addRow(i / 2, new Label((String) pairs[i]), (Node) pairs[i + 1]);
        }
        return grid;
    }

    /** Показує форму; вона закривається лише після успішного збереження. */
    static boolean showForm(String title, Node content, String okText, Action onSave) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Скасувати", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, cancel);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().lookupButton(ok).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                onSave.run();
            } catch (Exception e) {
                Dialogs.error(e);
                event.consume();
            }
        });
        return dialog.showAndWait().filter(button -> button == ok).isPresent();
    }
}
