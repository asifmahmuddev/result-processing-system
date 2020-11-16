package com.result.ui;

import com.result.model.Account;
import com.result.service.ApplicationServices;
import com.result.util.CheckedRunnable;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public final class ChangePasswordController extends FxmlController {

    private static final String CHANGE_OWN_TITLE = "Change Your Password";
    private static final String CHANGE_OWN_INTRO = "Enter your current password, then the new one twice.";
    private static final String RESET_TITLE_FORMAT = "Reset the Password of %s";
    private static final String RESET_INTRO = "Give the teacher the new password; the teacher can change it after logging in.";
    private static final String OWN_PASSWORD_CHANGED_MESSAGE = "Use the new password the next time you log in.";
    private static final String TEACHER_PASSWORD_CHANGED_MESSAGE_FORMAT = "%s can now log in with the new password.";

    @FXML
    private VBox root;
    @FXML
    private Label titleLabel;
    @FXML
    private Label introLabel;
    @FXML
    private GridPane currentPasswordGrid;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label messageLabel;

    private CheckedRunnable saveAction;
    private String changedMessage;

    public ChangePasswordController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    void changeOwn(Account account) {
        titleLabel.setText(CHANGE_OWN_TITLE);
        introLabel.setText(CHANGE_OWN_INTRO);
        changedMessage = OWN_PASSWORD_CHANGED_MESSAGE;
        saveAction = () -> accountService.changePassword(
            account, currentPasswordField.getText(), passwordField.getText(), confirmPasswordField.getText()
        );
    }

    void resetForTeacher(Account admin, Account teacher) {
        titleLabel.setText(String.format(RESET_TITLE_FORMAT, teacher.getDisplayName()));
        introLabel.setText(RESET_INTRO);
        hide(currentPasswordGrid);
        changedMessage = String.format(TEACHER_PASSWORD_CHANGED_MESSAGE_FORMAT, teacher.getName());
        saveAction = () -> accountService.resetTeacherPassword(admin, teacher.getAccountId(), passwordField.getText(), confirmPasswordField.getText());
    }

    @FXML
    private void save() {
        boolean saved = runOrShowError(saveAction, messageLabel);
        currentPasswordField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        if (saved) {
            Alerts.showInformation(getWindow(), PASSWORD_CHANGED_HEADER, changedMessage);
            closeWindow();
        }
    }
}
