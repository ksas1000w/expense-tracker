package com.expensetracker.client;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    private static Stage primary;

    public static Stage getPrimaryStage() { return primary; }

    @Override
    public void start(Stage stage) {
        primary = stage;
        ExpenseView view = new ExpenseView();
        Scene scene = new Scene(view.root(), 1000, 700);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Учёт расходов");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
