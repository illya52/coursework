package ua.sumdu.coursework.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import ua.sumdu.coursework.model.Department;
import ua.sumdu.coursework.model.DepartmentSummary;
import ua.sumdu.coursework.model.Employee;
import ua.sumdu.coursework.model.EmployeeFilter;
import ua.sumdu.coursework.model.SortOrder;
import ua.sumdu.coursework.service.CompanyService;
import ua.sumdu.coursework.service.ValidationException;
import ua.sumdu.coursework.service.Validator;

/** Вкладка «Працівники»: список, пошук, фільтри та операції. */
class EmployeePane extends BorderPane {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final CompanyService service;
    private final Runnable onDataChanged;

    private final TableView<Employee> table = new TableView<>();
    private final TextField nameField = new TextField();
    private final ComboBox<Department> departmentBox = new ComboBox<>();
    private final TextField minField = new TextField();
    private final TextField maxField = new TextField();
    private final ComboBox<SortOrder> sortBox =
            new ComboBox<>(FXCollections.observableArrayList(SortOrder.values()));
    private final Label countLabel = new Label();
    private final Label payrollLabel = new Label();
    private List<DepartmentSummary> departments = List.of();

    EmployeePane(CompanyService service, Runnable onDataChanged) {
        this.service = service;
        this.onDataChanged = onDataChanged;
        buildColumns();

        nameField.setPromptText("Ім'я або його частина");
        departmentBox.setPromptText("Усі підрозділи");
        departmentBox.setPrefWidth(200);
        // Без власної комірки підказка зникає після скидання вибору
        departmentBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Department item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Усі підрозділи" : item.name());
            }
        });
        minField.setPromptText("від");
        maxField.setPromptText("до");
        minField.setPrefWidth(90);
        maxField.setPrefWidth(90);
        sortBox.setValue(SortOrder.BY_NAME);

        nameField.setOnAction(e -> reload());
        minField.setOnAction(e -> reload());
        maxField.setOnAction(e -> reload());
        departmentBox.setOnAction(e -> reload());
        sortBox.setOnAction(e -> reload());

        HBox filters = row(new Label("Пошук:"), nameField, new Label("Підрозділ:"), departmentBox,
                new Label("Зарплата:"), minField, maxField);
        HBox sorting = row(new Label("Сортування:"), sortBox,
                button("Застосувати", this::reload), button("Скинути", this::resetFilters));
        setTop(new VBox(8, filters, sorting));

        Button add = button("Додати", () -> edit(null));
        Button change = button("Редагувати", this::editSelected);
        Button delete = button("Видалити", this::deleteSelected);
        Button transfer = button("Перевести", this::transferSelected);
        payrollLabel.setStyle("-fx-font-weight: bold;");
        setBottom(new VBox(8, row(countLabel, payrollLabel), row(add, change, delete, transfer)));

        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        setPadding(new Insets(10));
    }

    /** Оновлює список підрозділів, зберігаючи вибір, і таблицю працівників. */
    void refresh(List<DepartmentSummary> newDepartments) {
        departments = newDepartments;
        Department selected = departmentBox.getValue();
        departmentBox.setOnAction(null);
        departmentBox.getItems().setAll(departments.stream().map(DepartmentSummary::department).toList());
        departmentBox.setValue(selected == null ? null : departmentBox.getItems().stream()
                .filter(d -> d.id() == selected.id()).findFirst().orElse(null));
        departmentBox.setOnAction(e -> reload());
        reload();
    }

    private void reload() {
        try {
            Department department = departmentBox.getValue();
            EmployeeFilter filter = new EmployeeFilter(
                    nameField.getText(),
                    department == null ? null : department.id(),
                    Validator.parseAmount(minField.getText(), "Зарплата від"),
                    Validator.parseAmount(maxField.getText(), "Зарплата до"),
                    sortBox.getValue());
            table.getItems().setAll(service.findEmployees(filter));
            countLabel.setText("Знайдено працівників: " + table.getItems().size());
            showPayroll(department);
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
    }

    /** Фонд рахується за всіма працівниками підрозділу, незалежно від інших фільтрів. */
    private void showPayroll(Department department) {
        payrollLabel.setText(department == null
                ? "Виберіть підрозділ, щоб побачити фонд заробітної плати"
                : departments.stream()
                        .filter(s -> s.department().id() == department.id())
                        .map(s -> "Фонд зарплати підрозділу «" + department.name() + "»: "
                                + money(s.payroll()))
                        .findFirst().orElse(""));
    }

    private void resetFilters() {
        nameField.clear();
        minField.clear();
        maxField.clear();
        departmentBox.setValue(null);
        sortBox.setValue(SortOrder.BY_NAME);
        reload();
    }

    private void editSelected() {
        Employee selected = selected();
        if (selected != null) {
            edit(selected);
        }
    }

    private void edit(Employee employee) {
        boolean isNew = employee == null;
        TextField number = new TextField();
        try {
            number.setText(String.valueOf(isNew ? service.nextEmployeeId() : employee.id()));
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
            return;
        }
        number.setDisable(!isNew);
        TextField name = new TextField(isNew ? "" : text(employee.name()));
        TextField job = new TextField(isNew ? "" : text(employee.job()));
        TextField salary = new TextField(isNew ? "" : text(employee.salary()));
        TextField commission = new TextField(isNew ? "" : text(employee.commission()));
        DatePicker hireDate = new DatePicker(isNew ? LocalDate.now() : employee.hireDate());

        ComboBox<Option> department = new ComboBox<>();
        department.getItems().add(new Option(null, "(без підрозділу)"));
        departments.forEach(s -> department.getItems()
                .add(new Option(s.department().id(), s.department().name())));
        select(department, isNew ? null : employee.departmentId());

        ComboBox<Option> manager = new ComboBox<>();
        manager.getItems().add(new Option(null, "(без керівника)"));
        try {
            service.findEmployees(EmployeeFilter.all()).stream()
                    .filter(e -> isNew || e.id() != employee.id())
                    .forEach(e -> manager.getItems()
                            .add(new Option(e.id(), e.name() + " (" + e.id() + ")")));
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
            return;
        }
        select(manager, isNew ? null : employee.managerId());

        boolean saved = Forms.showForm(
                isNew ? "Новий працівник" : "Редагування працівника",
                Forms.grid("Номер", number, "Ім'я", name, "Посада", job, "Керівник", manager,
                        "Дата прийняття", hireDate, "Зарплата", salary,
                        "Комісійні", commission, "Підрозділ", department),
                "Зберегти",
                () -> {
                    Integer id = Validator.parseNumber(number.getText(), "Номер");
                    Validator.requireText(job.getText(), "Посада", 9);
                    Validator.requireText(salary.getText(), "Зарплата", 20);
                    if (hireDate.getValue() == null) {
                        throw new ValidationException("Вкажіть дату прийняття на роботу.");
                    }
                    service.saveEmployee(new Employee(
                            id == null ? 0 : id, name.getText(), job.getText(),
                            manager.getValue().id(), null, hireDate.getValue(),
                            Validator.parseAmount(salary.getText(), "Зарплата"),
                            Validator.parseAmount(commission.getText(), "Комісійні"),
                            department.getValue().id(), null), isNew);
                });
        if (saved) {
            onDataChanged.run();
        }
    }

    private static void select(ComboBox<Option> box, Integer id) {
        box.setValue(box.getItems().stream()
                .filter(o -> Objects.equals(o.id(), id))
                .findFirst().orElse(box.getItems().get(0)));
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private void deleteSelected() {
        Employee employee = selected();
        if (employee == null || !Dialogs.confirm("Видалити працівника " + employee.name()
                + "? Його підлеглі перейдуть до його керівника.")) {
            return;
        }
        try {
            service.deleteEmployee(employee.id());
        } catch (SQLException | RuntimeException e) {
            Dialogs.error(e);
        }
        onDataChanged.run();
    }

    private void transferSelected() {
        Employee employee = selected();
        if (employee == null) {
            return;
        }
        ComboBox<Department> target = new ComboBox<>(departmentBox.getItems()
                .filtered(d -> !Objects.equals(d.id(), employee.departmentId())));
        boolean done = Forms.showForm("Переведення працівника",
                Forms.grid("Працівник", new Label(employee.name()),
                        "Поточний підрозділ", new Label(text(employee.departmentName())),
                        "Новий підрозділ", target),
                "Перевести",
                () -> service.transferEmployee(employee, target.getValue()));
        if (done) {
            onDataChanged.run();
        }
    }

    private Employee selected() {
        Employee employee = table.getSelectionModel().getSelectedItem();
        if (employee == null) {
            Dialogs.info("Спочатку виберіть працівника в таблиці.");
        }
        return employee;
    }

    private void buildColumns() {
        table.getColumns().add(column("Номер", 70, Employee::id));
        table.getColumns().add(column("Ім'я", 150, Employee::name));
        table.getColumns().add(column("Посада", 110, Employee::job));
        table.getColumns().add(column("Керівник", 110, Employee::managerName));
        table.getColumns().add(column("Прийнятий", 100,
                e -> e.hireDate() == null ? "" : e.hireDate().format(DATE)));
        TableColumn<Employee, BigDecimal> salary = column("Зарплата", 100, Employee::salary);
        salary.setStyle("-fx-alignment: CENTER-RIGHT;");
        table.getColumns().add(salary);
        TableColumn<Employee, BigDecimal> commission =
                column("Комісійні", 100, Employee::commission);
        commission.setStyle("-fx-alignment: CENTER-RIGHT;");
        table.getColumns().add(commission);
        table.getColumns().add(column("Підрозділ", 140, Employee::departmentName));
        // Порядок задає список «Сортування», тому сортування за заголовком вимкнено
        table.getColumns().forEach(c -> c.setSortable(false));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Немає записів"));
    }

    private static <T> TableColumn<Employee, T> column(String title, int width,
                                                       Function<Employee, T> value) {
        TableColumn<Employee, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    static String money(BigDecimal amount) {
        return String.format("%,.2f", amount);
    }

    private static Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static HBox row(javafx.scene.Node... nodes) {
        HBox box = new HBox(8, nodes);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
