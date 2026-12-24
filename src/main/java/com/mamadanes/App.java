package com.mamadanes;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public final class App extends Application {
    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage stage) {
        Label nama = new Label("Mama Danes • Toko sembako");
        nama.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #195843;");
        StackPane layar = new StackPane(nama);
        layar.setStyle("-fx-background-color: #f5f7f4;");
        stage.setTitle("Mama Danes");
        stage.setScene(new Scene(layar, 960, 640));
        stage.show();
    }
}
