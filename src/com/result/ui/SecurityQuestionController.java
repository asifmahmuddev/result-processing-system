package com.result.ui;

import com.result.model.Account;
import com.result.model.SecurityQuestion;
import com.result.service.ApplicationServices;
import com.result.util.CheckedRunnable;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public final class SecurityQuestionController extends FxmlController {

    private static final String CHANGE_OWN_TITLE = "Change Your Security Question";
    private static final String CHANGE_OWN_INTRO = "The question and answer let you choose a new password if you forget yours.";
    private static final String RESET_TITLE_FORMAT = "Reset the Security Question of %s";
    private static final String RESET_INTRO = "Give the teacher the new answer; the teacher can change the question after logging in.";
    private static final String QUESTION_CHANGED_HEADER = "Security question changed";
    private static final String OWN_QUESTION_CHANGED_MESSAGE = "Use the new answer if you forget your password.";
    private static final String TEACHER_QUESTION_CHANGED_MESSAGE_FORMAT = "%s can now recover the password with the new answer.";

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
    private ComboBox<SecurityQuestion> securityQuestionChoice;
    @FXML
    private TextField answerField;
    @FXML
    private Label messageLabel;

    private CheckedRunnable saveAction;
    private String changedMessage;

    public SecurityQuestionController(ApplicationServices services, Navigator navigator) {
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

    void changeOwn(Account account) {
        titleLabel.setText(CHANGE_OWN_TITLE);
        introLabel.setText(CHANGE_OWN_INTRO);
        securityQuestionChoice.setValue(account.getSecurityQuestion());
        changedMessage = OWN_QUESTION_CHANGED_MESSAGE;
        saveAction = () -> accountService.changeSecurityQuestion(
            account, currentPasswordField.getText(), securityQuestionChoice.getValue(), answerField.getText()
        );
    }

    void resetForTeacher(Account admin, Account teacher) {
        titleLabel.setText(String.format(RESET_TITLE_FORMAT, teacher.getDisplayName()));
        introLabel.setText(RESET_INTRO);
        hide(currentPasswordGrid);
        securityQuestionChoice.setValue(teacher.getSecurityQuestion());
        changedMessage = String.format(TEACHER_QUESTION_CHANGED_MESSAGE_FORMAT, teacher.getName());
        saveAction = () -> accountService.resetTeacherSecurityQuestion(
            admin, teacher.getAccountId(), securityQuestionChoice.getValue(), answerField.getText()
        );
    }

    @FXML
    private void save() {
        boolean saved = runOrShowError(saveAction, messageLabel);
        currentPasswordField.clear();
        if (saved) {
            Alerts.showInformation(getWindow(), QUESTION_CHANGED_HEADER, changedMessage);
            closeWindow();
        }
    }
}
