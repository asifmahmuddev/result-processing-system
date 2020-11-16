package com.result.ui;

import com.result.model.SecurityQuestion;
import com.result.service.ApplicationServices;
import com.result.service.PasswordRecovery;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.Optional;

public final class ForgotPasswordController extends FxmlController {

    @FXML
    private VBox root;
    @FXML
    private TextField accountIdField;
    @FXML
    private ComboBox<SecurityQuestion> securityQuestionChoice;
    @FXML
    private TextField answerField;
    @FXML
    private Label messageLabel;

    public ForgotPasswordController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void initialize() {
        securityQuestionChoice.getItems().setAll(SecurityQuestion.values());
    }

    @FXML
    private void next() {
        Optional<PasswordRecovery> recovery = getOrShowError(
            () -> accountService.verifyRecovery(accountIdField.getText(), securityQuestionChoice.getValue(), answerField.getText()), messageLabel
        );
        if (recovery.isPresent()) {
            navigator.showResetPassword(recovery.get());
        } else {
            answerField.clear();
        }
    }

    @FXML
    private void back() {
        navigator.showLogin();
    }
}
