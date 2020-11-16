package com.result.ui;

import com.result.service.ApplicationServices;
import com.result.service.PasswordRecovery;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;

public final class ResetPasswordController extends FxmlController {

    private static final String PASSWORD_CHANGED_MESSAGE = "You can now log in with your new password.";

    @FXML
    private VBox root;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label messageLabel;

    private PasswordRecovery recovery;

    public ResetPasswordController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    void setRecovery(PasswordRecovery recovery) {
        this.recovery = recovery;
    }

    @FXML
    private void savePassword() {
        boolean saved = runOrShowError(() -> accountService.resetPassword(recovery, passwordField.getText(), confirmPasswordField.getText()), messageLabel);
        if (!saved) {
            passwordField.clear();
            confirmPasswordField.clear();
            return;
        }

        Alerts.showInformation(getWindow(), PASSWORD_CHANGED_HEADER, PASSWORD_CHANGED_MESSAGE);
        navigator.showLogin();
    }

    @FXML
    private void back() {
        navigator.showForgotPassword();
    }
}
