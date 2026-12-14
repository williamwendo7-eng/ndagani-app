package com.ndagani.view;

import com.ndagani.AppContext;
import com.ndagani.dao.DaoException;
import com.ndagani.model.User;
import com.ndagani.security.AuthService;
import com.ndagani.security.Session;
import java.io.IOException;
import java.util.Optional;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Controller of login.fxml. Contains no SQL: it only calls AuthService. */
public class LoginController {
    private static final int MAX_ATTEMPTS = 3;
    private static final int LOCK_SECONDS = 30;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label messageLabel;

    private final AuthService authService = AppContext.authService();
    private int failedAttempts = 0;

    @FXML
    private void onLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Enter your username and password.");
            return;
        }
        try {
            Optional<User> user = authService.login(username, password);
            if (user.isPresent()) {
                failedAttempts = 0;
                Session.setCurrentUser(user.get());
                openMainWindow();
            } else {
                failedAttempts++;
                passwordField.clear();
                if (failedAttempts >= MAX_ATTEMPTS) {
                    startLockout();
                } else {
                    messageLabel.setText("Wrong username or password. Attempts left: "
                            + (MAX_ATTEMPTS - failedAttempts));
                }
            }
        } catch (DaoException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.setHeaderText("Database error");
            alert.showAndWait();
        }
    }

    /** Disables the Login button for 30 seconds, counting down once per second. */
    private void startLockout() {
        loginButton.setDisable(true);
        int[] remaining = { LOCK_SECONDS };
        messageLabel.setText("Too many failed attempts. Try again in " + remaining[0] + " seconds.");

        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            remaining[0]--;
            messageLabel.setText("Too many failed attempts. Try again in " + remaining[0] + " seconds.");
        }));
        timer.setCycleCount(LOCK_SECONDS);
        timer.setOnFinished(e -> {
            loginButton.setDisable(false);
            failedAttempts = 0;
            messageLabel.setText("You can try again.");
        });
        timer.play();
    }

    private void openMainWindow() {
        try {
            Parent root = new FXMLLoader(getClass().getResource("main.fxml")).load();
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1050, 680));
            stage.setTitle("Ndagani Agrovet POS");
            stage.setResizable(true);
            stage.centerOnScreen();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not open the main window: " + e.getMessage()).showAndWait();
        }
    }
}
