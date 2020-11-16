package com.result.ui;

import com.result.model.Account;
import com.result.service.ApplicationServices;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.Optional;

public final class LoginController extends FxmlController {

    private static final String CREDENTIALS_REQUIRED_MESSAGE = "Enter your user ID and password.";
    private static final String LOGIN_FAILED_MESSAGE = "The user ID or password is incorrect.";

    @FXML
    private VBox root;
    @FXML
    private TextField accountIdField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label messageLabel;

    public LoginController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void logIn() {
        if (accountIdField.getText().trim().isEmpty() || passwordField.getText().isEmpty()) {
            messageLabel.setText(CREDENTIALS_REQUIRED_MESSAGE);
            return;
        }

        Optional<Account> account = accountService.logIn(accountIdField.getText(), passwordField.getText());
        if (account.isPresent()) {
            navigator.showHome(account.get());
            return;
        }

        messageLabel.setText(LOGIN_FAILED_MESSAGE);
        passwordField.clear();
        passwordField.requestFocus();
    }

    @FXML
    private void showForgotPassword() {
        navigator.showForgotPassword();
    }

    @FXML
    private void exit() {
        Platform.exit();
    }
}
