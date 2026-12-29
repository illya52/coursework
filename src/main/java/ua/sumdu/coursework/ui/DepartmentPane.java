package ua.sumdu.coursework.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

import ua.sumdu.coursework.model.Department;
import ua.sumdu.coursework.model.DepartmentSummary;
import ua.sumdu.coursework.service.CompanyService;
import ua.sumdu.coursework.service.Validator;

/** Вкладка «Підрозділи». */
class DepartmentPane extends BorderPane {

    private final CompanyService service;
    private final Runnable onDataChanged;
    private final TableView<DepartmentSummary> table = new TableView<>();

    DepartmentPane(CompanyService service, Runnable onDataChanged) {
        this.service = service;
        this.onDataChanged = onDataChanged;

        table.getColumns().add(column("Номер", 90, s -> s.department().id()));
        table.getColumns().add(column("Назва", 250, s -> s.department().name()));
        table.getColumns().add(column("Розташування", 250, s -> s.department().location()));
        table.getColumns().add(column("Працівників", 110, DepartmentSummary::employeeCount));
        table.getColumns().add(column("Фонд зарплати", 180,
                s -> EmployeePane.money(s.payroll())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Немає записів"));

        Button add = new Button("Додати");
        add.setOnAction(e -> edit(null));
        Button change = new Button("Редагувати");
        change.setOnAction(e -> {
            Department selected = selected();
            if (selected != null) {
                edit(selected);
            }
        });
        Button delete = new Button("Видалити");
        delete.setOnAction(e -> deleteSelected());

        setCenter(table);
        setBottom(new HBox(8, add, change, delete));
        BorderPane.setMargin(table, new Insets(0, 0, 10, 0));
        setPadding(new Insets(10));
    }

    void refresh(List<DepartmentSummary> departments) {
        table.getItems().setAll(departments);
    }

    private void edit(Department department) {
        boolean isNew = department == null;
        TextField number = new TextField(isNew ? "" : String.valueOf(department.id()));
        number.setDisable(!isNew);
        TextField name = new TextField(isNew ? "" : department.name());
        TextField location = new TextField(
                isNew || department.location() == null ? "" : department.location());
        boolean saved = Forms.showForm(
                isNew ? "Новий підрозділ" : "Редагування підрозділу",
                Forms.grid("Номер", number, "Назва", name, "Розташування", location),
                "Зберегти",
                () -> {
                    Integer id = Validator.parseNumber(number.getText(), "Номер");
                    service.saveDepartment(new Department(id == null ? 0 : id,
                            name.getText(), location.getText()), isNew);
                });
        if (saved) {
            onDataChanged.run();
        }
    }

    private void deleteSelected() {
        Department department = selected();
        if (department == null || !Dialogs.confirm("Видалити підрозділ «" + department.name() + "»?")) {
            return;
        }
        try {
            service.deleteDepartment(department.id());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
        onDataChanged.run();
    }

    private Department selected() {
        DepartmentSummary summary = table.getSelectionModel().getSelectedItem();
        if (summary == null) {
            Dialogs.info("Спочатку виберіть підрозділ у таблиці.");
            return null;
        }
        return summary.department();
    }

    private static <T> TableColumn<DepartmentSummary, T> column(
            String title, int width, Function<DepartmentSummary, T> value) {
        TableColumn<DepartmentSummary, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }
}
