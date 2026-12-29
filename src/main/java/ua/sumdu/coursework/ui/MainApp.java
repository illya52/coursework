package ua.sumdu.coursework.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import ua.sumdu.coursework.db.ConnectionManager;
import ua.sumdu.coursework.model.DepartmentSummary;
import ua.sumdu.coursework.service.CompanyService;
import ua.sumdu.coursework.service.JsonService;

/** Точка входу: вікно входу та головне вікно з двома вкладками. */
public class MainApp extends Application {

    private CompanyService service;
    private JsonService json;
    private EmployeePane employeePane;
    private DepartmentPane departmentPane;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.forLanguageTag("uk-UA"));
        ConnectionManager connections = new LoginDialog().showAndWait().orElse(null);
        if (connections == null) {
            return;
        }
        service = new CompanyService(connections);
        json = new JsonService(connections);
        employeePane = new EmployeePane(service, this::refresh);
        departmentPane = new DepartmentPane(service, this::refresh);

        Tab employeeTab = new Tab("Працівники", employeePane);
        Tab departmentTab = new Tab("Підрозділи", departmentPane);
        TabPane tabs = new TabPane(employeeTab, departmentTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        MenuItem export = new MenuItem("Експорт у JSON...");
        export.setOnAction(e -> exportData(stage));
        MenuItem importItem = new MenuItem("Імпорт із JSON...");
        importItem.setOnAction(e -> importData(stage));

        BorderPane root = new BorderPane(tabs);
        root.setTop(new MenuBar(new Menu("Файл", null, export, importItem)));
        stage.setTitle("Облік працівників");
        stage.setScene(new Scene(root, 1100, 620));
        stage.show();
        refresh();
    }

    private void refresh() {
        try {
            List<DepartmentSummary> departments = service.findDepartments();
            departmentPane.refresh(departments);
            employeePane.refresh(departments);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void exportData(Stage stage) {
        FileChooser chooser = jsonChooser("Експорт даних");
        chooser.setInitialFileName("company.json");
        File file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        try {
            int count = json.exportTo(file.toPath());
            Dialogs.info("Експортовано працівників: " + count);
        } catch (SQLException | IOException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private void importData(Stage stage) {
        File file = jsonChooser("Імпорт даних").showOpenDialog(stage);
        if (file == null) {
            return;
        }
        try {
            int count = json.importFrom(file.toPath());
            Dialogs.info("Імпортовано працівників: " + count);
            refresh();
        } catch (SQLException | IOException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    private static FileChooser jsonChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        return chooser;
    }
}
