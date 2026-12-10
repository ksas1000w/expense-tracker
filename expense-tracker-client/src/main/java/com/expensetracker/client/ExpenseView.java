package com.expensetracker.client;

import com.expensetracker.client.model.Category;
import com.expensetracker.client.model.Expense;
import com.expensetracker.client.service.ApiClient;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Fix: this class was missing entirely; App.java referenced it and the client did not compile.
 * Main view: category bar, expense table, add form, date filter and totals.
 */
public class ExpenseView {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ApiClient api = new ApiClient();
    private final BorderPane root = new BorderPane();
    private final TableView<Expense> table = new TableView<>();
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final TextField amountField = new TextField();
    private final TextField descField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ColorPicker colorPicker = new ColorPicker(Color.web("#4CAF50"));
    private final TextField newCategoryField = new TextField();
    private final Label summaryLabel = new Label("Total: —");
    private final DatePicker fromPicker = new DatePicker(LocalDate.now().withDayOfMonth(1));
    private final DatePicker toPicker = new DatePicker(LocalDate.now());
    private final Label statusLabel = new Label();
    private final StringConverter<Category> categoryConverter = new StringConverter<>() {
        @Override public String toString(Category c) { return c == null ? "" : c.getName(); }
        @Override public Category fromString(String s) { return null; }
    };

    public ExpenseView() {
        buildTable();
        buildLayout();
        refreshData();
    }

    public BorderPane root() { return root; }

    private void buildTable() {
        TableColumn<Expense, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getExpenseDate() == null ? "" : c.getValue().getExpenseDate().format(DATE_FMT)));
        dateCol.setPrefWidth(110);

        TableColumn<Expense, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(c -> {
            Category cat = c.getValue().getCategory();
            return new SimpleStringProperty(cat == null ? "—" : cat.getName());
        });
        catCol.setPrefWidth(160);

        TableColumn<Expense, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescription() == null ? "" : c.getValue().getDescription()));
        descCol.setPrefWidth(260);

        TableColumn<Expense, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAmount() == null ? "" : String.format("%,.2f", c.getValue().getAmount())));
        amountCol.setPrefWidth(120);
        amountCol.setStyle("-fx-alignment: CENTER-RIGHT;");

        table.getColumns().setAll(List.of(dateCol, catCol, descCol, amountCol));
        table.setPlaceholder(new Label("No expenses yet"));
        table.setRowFactory(tv -> {
            TableRow<Expense> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) showEditDialog(row.getItem());
            });
            return row;
        });
    }

    private void buildLayout() {
        // top: category management
        Label catTitle = new Label("Categories");
        catTitle.getStyleClass().add("section-title");
        newCategoryField.setPromptText("New category name");
        newCategoryField.setPrefWidth(140);
        Button addCategoryBtn = new Button("Add category");
        addCategoryBtn.setOnAction(e -> addCategory());
        HBox.setMargin(addCategoryBtn, new Insets(0, 8, 0, 8));
        HBox catBar = new HBox(8, catTitle, newCategoryField, colorPicker, addCategoryBtn, statusLabel);
        catBar.setPadding(new Insets(10));
        catBar.getStyleClass().add("bar");
        root.setTop(catBar);

        // center: table
        VBox.setMargin(table, new Insets(0, 10, 0, 10));
        VBox center = new VBox(10, table, summaryLabel);
        center.setPadding(new Insets(10));
        root.setCenter(center);

        // bottom: add-expense form
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(10));
        form.add(new Label("Amount:"), 0, 0);
        form.add(amountField, 1, 0);
        form.add(new Label("Date:"), 2, 0);
        form.add(datePicker, 3, 0);
        form.add(new Label("Category:"), 0, 1);
        categoryBox.setConverter(categoryConverter);
        categoryBox.setPrefWidth(150);
        form.add(categoryBox, 1, 1);
        form.add(new Label("Description:"), 2, 1);
        descField.setPrefWidth(240);
        form.add(descField, 3, 1);

        Button saveBtn = new Button("Save expense");
        saveBtn.getStyleClass().add("primary");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> saveExpense(saveBtnTarget));
        HBox formRow = new HBox(10, form, saveBtn);
        formRow.setPadding(new Insets(10));
        formRow.getStyleClass().add("bar");
        root.setBottom(formRow);

        // right: date filter (CollapsiblePane-free simple implementation)
        VBox filterBox = new VBox(8);
        filterBox.setPadding(new Insets(10));
        filterBox.getStyleClass().add("bar");
        filterBox.setPrefWidth(230);
        Label filterTitle = new Label("Filter by date");
        filterTitle.getStyleClass().add("section-title");
        Button applyBtn = new Button("Apply");
        applyBtn.setOnAction(e -> refreshData());
        Button resetBtn = new Button("Reset");
        resetBtn.setOnAction(e -> { fromPicker.setValue(LocalDate.now().withDayOfMonth(1));
                                    toPicker.setValue(LocalDate.now());
                                    refreshData(); });
        Button deleteBtn = new Button("Delete selected");
        deleteBtn.getStyleClass().add("danger");
        deleteBtn.setOnAction(e -> deleteSelected());
        filterBox.getChildren().addAll(
                filterTitle,
                new Label("From:"), fromPicker,
                new Label("To:"), toPicker,
                applyBtn, resetBtn,
                new Separator(),
                new Label("Double-click a row to edit"),
                deleteBtn);
        root.setRight(filterBox);
    }

    private void refreshData() {
        try {
            List<Category> categories = api.getCategories();
            categoryBox.getItems().setAll(categories);
            if (!categories.isEmpty() && categoryBox.getSelectionModel().isEmpty()) {
                categoryBox.getSelectionModel().selectFirst();
            }

            LocalDate from = fromPicker.getValue();
            LocalDate to = toPicker.getValue();
            List<Expense> expenses = (from == null || to == null)
                    ? api.getExpenses()
                    : api.getExpenses(from, to);

            table.setItems(FXCollections.observableArrayList(expenses));
            BigDecimal total = expenses.stream()
                    .map(Expense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            summaryLabel.setText(String.format("%d expenses, total: %,.2f", expenses.size(), total));
            statusLabel.setText("");
        } catch (Exception ex) {
            statusLabel.setText("Server unavailable: " + ex.getMessage());
            showAlert("Connection error", "Could not reach the server.",
                    "Make sure expense-tracker-server is running on " + ApiClient.getBaseUrl());
        }
    }

    private void addCategory() {
        String name = newCategoryField.getText() == null ? "" : newCategoryField.getText().trim();
        if (name.isEmpty()) {
            showAlert("Validation", "Category name is required.", null);
            return;
        }
        try {
            Category created = api.createCategory(new Category(null, name, toHex(colorPicker.getValue())));
            newCategoryField.clear();
            refreshData();
            categoryBox.getSelectionModel().select(created);
        } catch (IOException | InterruptedException ex) {
            showIoError(ex);
        }
    }

    private void saveExpense(Expense existing) {
        String amountText = amountField.getText();
        if (amountText == null || amountText.isBlank()) {
            showAlert("Validation", "Amount is required.", null);
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.trim().replace(',', '.'));
            if (amount.signum() < 0) throw new NumberFormatException("negative");
        } catch (NumberFormatException nfe) {
            showAlert("Validation", "Amount must be a non-negative number.", null);
            return;
        }
        Category cat = categoryBox.getValue();
        LocalDate date = datePicker.getValue();
        if (cat == null || date == null) {
            showAlert("Validation", "Category and date are required.", null);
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
            showAlert("No selection", "Select an expense in the table first.", null);
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete expense " + selected.getId() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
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
        showAlert("Server error", "The request failed: " + ex.getMessage(), null);
        statusLabel.setText("Error: " + ex.getMessage());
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
