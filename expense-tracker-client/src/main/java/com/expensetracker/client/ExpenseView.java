package com.expensetracker.client;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.expensetracker.client.model.Category;
import com.expensetracker.client.model.Expense;
import com.expensetracker.client.service.ApiClient;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.StringConverter;

/**
 * Fix: this class was missing entirely; App.java referenced it and the client did not compile.
 * Main view: category bar, expense table, add form, date filter and totals.
 */
public class ExpenseView {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    // Русский формат чисел для итоговой строки и колонки «Сумма»
    private static final Locale RU = Locale.of("ru", "RU");

    /** Русское склонение слова «запись»: 1 запись, 2 записи, 5 записей */
    private static String expensePlural(int n) {
        int mod10 = n % 10, mod100 = n % 100;
        if (mod10 == 1 && mod100 != 11) return "запись";
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return "записи";
        return "записей";
    }

    private final ApiClient api = new ApiClient();
    private final BorderPane root = new BorderPane();
    private final TableView<Expense> table = new TableView<>();
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final TextField amountField = new TextField();
    private final TextField descField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ColorPicker colorPicker = new ColorPicker(Color.web("#4CAF50"));
    private final TextField newCategoryField = new TextField();
    private final Label summaryLabel = new Label("Итого: —");
    private final DatePicker fromPicker = new DatePicker(LocalDate.now().withDayOfMonth(1));
    private final DatePicker toPicker = new DatePicker(LocalDate.now());
    private final Label statusLabel = new Label();

    /** Идентификаторы категорий, выбранных фильтром (пусто = показывать все). */
    private final Set<Long> activeCategoryFilter = new LinkedHashSet<>();
    /** Все расходы текущей загрузки — до клиентской фильтрации по категориям. */
    private List<Expense> allLoaded = List.of();

    // ---- Бюджет на месяц: сколько осталось ----
    private final TextField budgetField = new TextField();
    private final Label remainderLabel = new Label();
    /** Бюджет на месяц, загруженный с сервера (null = ещё не загружен). */
    private BigDecimal monthlyBudget;

    // Русский формат даты в полях DatePicker (иначе берётся локаль JVM: 12/12/2026)
    private final StringConverter<LocalDate> dateConverter = new StringConverter<>() {
        @Override public String toString(LocalDate d) { return d == null ? "" : d.format(DATE_FMT); }
        @Override public LocalDate fromString(String s) {
            if (s == null || s.isBlank()) return null;
            try { return LocalDate.parse(s.trim(), DATE_FMT); }
            catch (Exception e) { return null; }
        }
    };

    public ExpenseView() {
        // русский формат дат во всех полях ввода даты
        datePicker.setConverter(dateConverter);
        fromPicker.setConverter(dateConverter);
        toPicker.setConverter(dateConverter);
        buildTable();
        buildLayout();
        refreshData();
    }

    public BorderPane root() { return root; }

    /**
     * Fix (color feature invisible): the chosen category color was saved to the DB
     * but never rendered anywhere in the UI. These helpers draw a small color
     * swatch next to the category name wherever it appears.
     */
    private static Color safeColor(String hex) {
        try { return (hex == null || hex.isBlank()) ? null : Color.web(hex); }
        catch (IllegalArgumentException e) { return null; }
    }

    /** Small rounded swatch for a category color; grey when no color is set. */
    private static Rectangle colorSwatch(Category cat, double size) {
        Color c = cat == null ? null : safeColor(cat.getColor());
        Rectangle sw = new Rectangle(size, size);
        if (c == null) {
            sw.setFill(Color.web("#c8ccd4"));
            sw.setStroke(Color.web("#aab0ba"));
        } else {
            sw.setFill(c);
            sw.setStroke(c.deriveColor(1, 1, 0.7, 1));
        }
        sw.setArcWidth(size * 0.35);
        sw.setArcHeight(size * 0.35);
        return sw;
    }

    /** «Маркер + название» для выпадающего списка и поля комбобокса. */
    private final StringConverter<Category> swatchConverter = new StringConverter<>() {
        @Override public String toString(Category c) { return c == null ? "" : c.getName(); }
        @Override public Category fromString(String s) { return null; }
    };

    private static javafx.scene.Node categoryBadge(Category cat) {
        javafx.scene.layout.HBox badge = new javafx.scene.layout.HBox(6);
        badge.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label name = new Label(cat == null ? "—" : cat.getName());
        badge.getChildren().setAll(colorSwatch(cat, 12), name);
        return badge;
    }

    private void buildTable() {
        TableColumn<Expense, String> dateCol = new TableColumn<>("Дата");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getExpenseDate() == null ? "" : c.getValue().getExpenseDate().format(DATE_FMT)));
        dateCol.setPrefWidth(110);

        TableColumn<Expense, Category> catCol = new TableColumn<>("Категория");
        // Fix: render the category color as a swatch next to the name
        catCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCategory()));
        catCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Category cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) {
                    setText(null); setGraphic(null);
                } else {
                    setText(null);
                    setGraphic(categoryBadge(cat));
                }
            }
        });
        catCol.setPrefWidth(160);

        TableColumn<Expense, String> descCol = new TableColumn<>("Описание");
        descCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescription() == null ? "" : c.getValue().getDescription()));
        descCol.setPrefWidth(260);

        TableColumn<Expense, String> amountCol = new TableColumn<>("Сумма");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAmount() == null ? "" : String.format(RU, "%,.2f", c.getValue().getAmount())));
        amountCol.setPrefWidth(120);
        amountCol.setStyle("-fx-alignment: CENTER-RIGHT;");

        table.getColumns().setAll(List.of(dateCol, catCol, descCol, amountCol));
        table.setPlaceholder(new Label("Расходов пока нет"));
        table.setRowFactory(tv -> {
            TableRow<Expense> row = new TableRow<>() {
                @Override protected void updateItem(Expense item, boolean empty) {
                    super.updateItem(item, empty);
                    // Fix: color stripe on the left of each row in the category color
                    Color c = (empty || item == null || item.getCategory() == null)
                            ? null : safeColor(item.getCategory().getColor());
                    if (c == null) {
                        setStyle(""); setBorder(null);
                    } else {
                        setBorder(new javafx.scene.layout.Border(new javafx.scene.layout.BorderStroke(
                                c, javafx.scene.layout.BorderStrokeStyle.SOLID,
                                javafx.scene.layout.CornerRadii.EMPTY,
                                new javafx.scene.layout.BorderWidths(0, 0, 0, 3))));
                    }
                }
            };
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) showEditDialog(row.getItem());
            });
            return row;
        });
    }

    private void buildLayout() {
        // top: category management
        Label catTitle = new Label("Категории");
        catTitle.getStyleClass().add("section-title");
        newCategoryField.setPromptText("Название новой категории");
        newCategoryField.setPrefWidth(140);
        Button addCategoryBtn = new Button("Добавить категорию");
        addCategoryBtn.setOnAction(e -> addCategory());
        HBox.setMargin(addCategoryBtn, new Insets(0, 8, 0, 8));
        HBox catBar = new HBox(8, catTitle, newCategoryField, colorPicker, addCategoryBtn, statusLabel);
        catBar.setPadding(new Insets(10));
        catBar.getStyleClass().add("bar");
        root.setTop(catBar);

        // center: table + сводка (итоги + остаток бюджета)
        summaryLabel.getStyleClass().add("summary");
        remainderLabel.getStyleClass().add("remainder");
        VBox.setMargin(table, new Insets(0, 10, 0, 10));
        VBox center = new VBox(10, table, summaryLabel, remainderLabel);
        center.setPadding(new Insets(10));
        root.setCenter(center);

        // bottom: add-expense form
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(10));
        form.add(new Label("Сумма:"), 0, 0);
        form.add(amountField, 1, 0);
        form.add(new Label("Дата:"), 2, 0);
        form.add(datePicker, 3, 0);
        form.add(new Label("Категория:"), 0, 1);
        // Fix: category combo showed plain text; now it shows the color swatch too
        categoryBox.setConverter(swatchConverter);
        categoryBox.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(Category cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) { setText(null); setGraphic(null); }
                else { setText(null); setGraphic(categoryBadge(cat)); }
            }
        });
        categoryBox.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(Category cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) { setText("—"); setGraphic(null); }
                else { setText(null); setGraphic(categoryBadge(cat)); }
            }
        });
        categoryBox.setPrefWidth(170);
        form.add(categoryBox, 1, 1);
        form.add(new Label("Описание:"), 2, 1);
        descField.setPrefWidth(240);
        form.add(descField, 3, 1);

        Button saveBtn = new Button("Сохранить расход");
        saveBtn.getStyleClass().add("primary");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> saveExpense(saveBtnTarget));
        HBox formRow = new HBox(10, form, saveBtn);
        formRow.setPadding(new Insets(10));
        formRow.getStyleClass().add("bar");
        root.setBottom(formRow);

        // right: filters (date + categories); scrollable so many categories fit
        VBox filterBox = new VBox(8);
        filterBox.setPadding(new Insets(10));
        filterBox.getStyleClass().add("bar");
        Label dateTitle = new Label("Фильтр по дате");
        dateTitle.getStyleClass().add("section-title");
        Button applyBtn = new Button("Применить");
        applyBtn.setOnAction(e -> refreshData());
        Button resetBtn = new Button("Сбросить");
        resetBtn.setOnAction(e -> { fromPicker.setValue(LocalDate.now().withDayOfMonth(1));
                                    toPicker.setValue(LocalDate.now());
                                    activeCategoryFilter.clear();
                                    refreshData(); });

        // Раздел фильтра по категориям: кнопки-переключатели (чипы) с цветом категории.
        // Клик — оставить только выбранные категории; повторный клик — снять выбор.
        Label catFilterTitle = new Label("Фильтр по категориям");
        catFilterTitle.getStyleClass().add("section-title");
        catChipsBox = new FlowPane(6, 6);
        catChipsBox.getStyleClass().add("cat-chips");
        catFilterHint = new Label("Нажмите на категорию");
        catFilterHint.getStyleClass().add("hint");

        // Раздел «Бюджет на месяц»: поле ввода + кнопка; под таблицей появится
        // строка «Осталось: …» / «Перерасход: …».
        Label budgetTitle = new Label("Бюджет на месяц");
        budgetTitle.getStyleClass().add("section-title");
        budgetField.setPromptText("например, 50000");
        budgetField.setId("budgetField");
        Button saveBudgetBtn = new Button("Сохранить бюджет");
        saveBudgetBtn.setMaxWidth(Double.MAX_VALUE);
        saveBudgetBtn.getStyleClass().add("primary");
        saveBudgetBtn.setOnAction(e -> saveBudget());

        Button deleteBtn = new Button("Удалить выбранное");
        deleteBtn.getStyleClass().add("danger");
        deleteBtn.setOnAction(e -> deleteSelected());
        filterBox.getChildren().addAll(
                dateTitle,
                new Label("С:"), fromPicker,
                new Label("По:"), toPicker,
                applyBtn, resetBtn,
                new Separator(),
                catFilterTitle, catChipsBox, catFilterHint,
                new Separator(),
                budgetTitle, budgetField, saveBudgetBtn,
                new Separator(),
                new Label("Двойной клик по строке — редактирование"),
                deleteBtn);
        ScrollPane filterScroll = new ScrollPane(filterBox);
        filterScroll.setFitToWidth(true);
        filterScroll.setPrefWidth(248);
        filterScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setRight(filterScroll);
    }

    private FlowPane catChipsBox;
    private Label catFilterHint;

    private ToggleButton categoryChip(Category cat) {
        ToggleButton chip = new ToggleButton(cat.getName());
        chip.getStyleClass().add("cat-chip");
        // цветной кружок внутри кнопки
        Rectangle dot = colorSwatch(cat, 10);
        chip.setGraphic(dot);
        chip.setMaxWidth(Double.MAX_VALUE);
        chip.setOnAction(ev -> {
            if (chip.isSelected()) activeCategoryFilter.add(cat.getId());
            else activeCategoryFilter.remove(cat.getId());
            applyCategoryFilter();
        });
        return chip;
    }

    private void rebuildCategoryChips(List<Category> categories) {
        catChipsBox.getChildren().clear();
        for (Category cat : categories) {
            if (cat.getId() == null) continue;
            ToggleButton chip = categoryChip(cat);
            chip.setSelected(activeCategoryFilter.contains(cat.getId()));
            catChipsBox.getChildren().add(chip);
        }
        Set<Long> existingIds = new LinkedHashSet<>();
        for (Category c : categories) if (c.getId() != null) existingIds.add(c.getId());
        activeCategoryFilter.retainAll(existingIds);
        if (categories.isEmpty()) {
            catFilterHint.setText("Сначала создайте категорию");
        } else {
            catFilterHint.setText(activeCategoryFilter.isEmpty()
                    ? "Нажмите на категорию"
                    : "Показаны " + activeCategoryFilter.size() + " из " + categories.size());
        }
    }

    /** Показывает в таблице только расходы выбранных категорий (пустой выбор = все). */
    private void applyCategoryFilter() {
        List<Expense> shown = activeCategoryFilter.isEmpty()
                ? allLoaded
                : allLoaded.stream()
                        .filter(x -> x.getCategory() != null
                                && x.getCategory().getId() != null
                                && activeCategoryFilter.contains(x.getCategory().getId()))
                        .toList();
        table.setItems(FXCollections.observableArrayList(shown));
        BigDecimal total = shown.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        summaryLabel.setText(String.format(RU, "%d " + expensePlural(shown.size())
                + ", итого: %,.2f", shown.size(), total));
        if (!catChipsBox.getChildren().isEmpty()) {
            catFilterHint.setText(activeCategoryFilter.isEmpty()
                    ? "Нажмите на категорию"
                    : "Показаны " + activeCategoryFilter.size() + " из "
                      + catChipsBox.getChildren().size());
        }
    }

    private void updateRemainder() {
        remainderLabel.getStyleClass().removeAll("over", "ok");
        if (monthlyBudget == null || monthlyBudget.signum() == 0) {
            remainderLabel.getStyleClass().add("hint");
            remainderLabel.setText("Бюджет не задан — введите его в панели справа");
            return;
        }
        remainderLabel.getStyleClass().remove("hint");
        BigDecimal spent = allLoaded.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal left = monthlyBudget.subtract(spent);
        int percent = monthlyBudget.signum() == 0 ? 0
                : spent.multiply(BigDecimal.valueOf(100))
                        .divide(monthlyBudget, 0, java.math.RoundingMode.HALF_UP)
                        .intValue();
        if (left.signum() >= 0) {
            remainderLabel.getStyleClass().add("ok");
            remainderLabel.setText(String.format(RU,
                    "Осталось: %,.2f из %,.2f (израсходовано %d %%)", left, monthlyBudget, percent));
        } else {
            remainderLabel.getStyleClass().add("over");
            remainderLabel.setText(String.format(RU,
                    "Перерасход: %,.2f (превышен бюджет %,.2f, израсходовано %d %%)",
                    left.abs(), monthlyBudget, percent));
        }
    }
    private void saveBudget() {
        String text = budgetField.getText();
        if (text == null || text.isBlank()) {
            showAlert("Проверка ввода", "Укажите сумму бюджета.", null);
            return;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim().replace(',', '.'));
            if (value.signum() < 0) throw new NumberFormatException("negative");
        } catch (NumberFormatException nfe) {
            showAlert("Проверка ввода", "Бюджет должен быть неотрицательным числом.", null);
            return;
        }
        try {
            monthlyBudget = api.setBudget(value);
            updateRemainder();
            statusLabel.setText("Бюджет сохранён: " + String.format(RU, "%,.2f", monthlyBudget));
        } catch (IOException | InterruptedException ex) {
            showIoError(ex);
        }
    }

    private void refreshData() {
        try {
            List<Category> categories = api.getCategories();
            categoryBox.getItems().setAll(categories);
            if (!categories.isEmpty() && categoryBox.getSelectionModel().isEmpty()) {
                categoryBox.getSelectionModel().selectFirst();
            }
            rebuildCategoryChips(categories);

            LocalDate from = fromPicker.getValue();
            LocalDate to = toPicker.getValue();
            allLoaded = (from == null || to == null)
                    ? api.getExpenses()
                    : api.getExpenses(from, to);

            applyCategoryFilter();

            monthlyBudget = api.getBudget();
            if (!budgetField.isFocused() || budgetField.getText() == null || budgetField.getText().isBlank()) {
                budgetField.setText(monthlyBudget.signum() == 0 ? "" : String.format(RU, "%,.2f", monthlyBudget));
            }
            updateRemainder();
            statusLabel.setText("");
        } catch (Exception ex) {
            statusLabel.setText("Сервер недоступен: " + ex.getMessage());
            showAlert("Ошибка соединения", "Не удалось связаться с сервером.",
                    "Убедитесь, что expense-tracker-server запущен по адресу " + ApiClient.getBaseUrl());
        }
    }

    private void addCategory() {
        String name = newCategoryField.getText() == null ? "" : newCategoryField.getText().trim();
        if (name.isEmpty()) {
            showAlert("Проверка ввода", "Укажите название категории.", null);
            return;
        }
        try {
            Category created = api.createCategory(new Category(null, name, toHex(colorPicker.getValue())));
            newCategoryField.clear();
            refreshData();
            // Fix: select by id, not by object reference — the fresh JSON object
            // is not the same instance as the one inside the combo items,
            // so the selection was silently dropped before
            categoryBox.getItems().stream()
                    .filter(c -> c.getId() != null && c.getId().equals(created.getId()))
                    .findFirst()
                    .ifPresentOrElse(
                            c -> categoryBox.getSelectionModel().select(c),
                            () -> categoryBox.getSelectionModel().selectFirst());
        } catch (IOException | InterruptedException ex) {
            showIoError(ex);
        }
    }

    private void saveExpense(Expense existing) {
        String amountText = amountField.getText();
        if (amountText == null || amountText.isBlank()) {
            showAlert("Проверка ввода", "Укажите сумму.", null);
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.trim().replace(',', '.'));
            if (amount.signum() < 0) throw new NumberFormatException("negative");
        } catch (NumberFormatException nfe) {
            showAlert("Проверка ввода", "Сумма должна быть неотрицательным числом.", null);
            return;
        }
        Category cat = categoryBox.getValue();
        LocalDate date = datePicker.getValue();
        if (cat == null || date == null) {
            showAlert("Проверка ввода", "Укажите категорию и дату.", null);
            return;
        }
        try {
            if (existing == null) {
                Expense e = new Expense();
                e.setAmount(amount);
                e.setExpenseDate(date);
                e.setCategory(cat);
                e.setDescription(descField.getText() == null ? "" : descField.getText().trim());
                api.createExpense(e);
            } else {
                existing.setAmount(amount);
                existing.setExpenseDate(date);
                existing.setCategory(cat);
                existing.setDescription(descField.getText() == null ? "" : descField.getText().trim());
                api.updateExpense(existing);
            }
            clearForm();
            refreshData();
        } catch (IOException | InterruptedException ex) {
            showIoError(ex);
        }
    }

    private void deleteSelected() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Ничего не выбрано", "Сначала выберите расход в таблице.", null);
            return;
        }
        // Явные русские подписки: у ButtonType.YES/NO текст зависит от локали JDK,
        // русской в комплекте JavaFX может не оказаться
        ButtonType yesBtn = new ButtonType("Да", ButtonBar.ButtonData.YES);
        ButtonType noBtn = new ButtonType("Нет", ButtonBar.ButtonData.NO);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить расход №" + selected.getId() + "?", yesBtn, noBtn);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(noBtn) == yesBtn) {
            try {
                api.deleteExpense(selected.getId());
                refreshData();
            } catch (IOException | InterruptedException ex) {
                showIoError(ex);
            }
        }
    }

    private void showEditDialog(Expense e) {
        amountField.setText(e.getAmount() == null ? "" : e.getAmount().toPlainString());
        descField.setText(e.getDescription() == null ? "" : e.getDescription());
        datePicker.setValue(e.getExpenseDate());
        if (e.getCategory() != null) {
            categoryBox.getItems().stream()
                    .filter(c -> c.getId() != null && c.getId().equals(e.getCategory().getId()))
                    .findFirst()
                    .ifPresent(c -> categoryBox.getSelectionModel().select(c));
        }
        // the Save button now updates this expense instead of creating a new one
        saveBtnTarget = e;
    }

    private Expense saveBtnTarget;

    private void clearForm() {
        amountField.clear();
        descField.clear();
        datePicker.setValue(LocalDate.now());
        saveBtnTarget = null;
    }

    private void showIoError(Exception ex) {
        showAlert("Ошибка сервера", "Запрос не выполнен: " + ex.getMessage(), null);
        statusLabel.setText("Ошибка: " + ex.getMessage());
    }

    private void showAlert(String title, String header, String content) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(title);
        a.setHeaderText(header);
        a.setContentText(content);
        a.showAndWait();
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
