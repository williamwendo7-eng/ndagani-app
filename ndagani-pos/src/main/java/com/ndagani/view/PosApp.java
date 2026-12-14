package com.ndagani.view;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Entry point of the JavaFX point-of-sale client. Starts on the login screen. */
public class PosApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(PosApp.class.getResource("login.fxml"));
        stage.setScene(new Scene(loader.load()));
        stage.setTitle("Ndagani Agrovet POS - Login");
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
