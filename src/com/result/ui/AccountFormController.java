package com.result.ui;

import com.result.config.DisplayConfig;
import com.result.model.Account;
import com.result.model.Gender;
import com.result.model.Position;
import com.result.model.Profile;
import com.result.model.Role;
import com.result.model.SecurityQuestion;
import com.result.service.ApplicationServices;
import com.result.service.ProfileInput;
import com.result.util.CheckedRunnable;
import com.result.util.DisplayFormats;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * One form for three jobs: setting up the admin account, the admin adding a teacher, and editing a profile.
 */
public final class AccountFormController extends FxmlController {

    private static final String ADMIN_SETUP_TITLE = "Set Up the Admin Account";
    private static final String ADMIN_SETUP_INTRO =
        "Welcome. Create the admin account first. The admin adds the teacher accounts and manages the course catalog.";
    private static final String ADMIN_CREATED_HEADER = "Admin account created";
    private static final String ADMIN_CREATED_MESSAGE_FORMAT = "You can now log in with the user ID %s.";
    private static final String CREATE_ACCOUNT_LABEL = "Create Account";
    private static final String EXIT_LABEL = "Exit";
    private static final String NEW_TEACHER_TITLE = "Add a Teacher";
    private static final String NEW_TEACHER_INTRO = "The teacher logs in with this user ID and password and can change them later.";
    private static final String ADD_TEACHER_LABEL = "Add Teacher";
    private static final String EDIT_PROFILE_TITLE_FORMAT = "Profile of %s";
    private static final String POSITION_SET_BY_ADMIN_INTRO = "Only the admin can change a position.";

    @FXML
    private VBox root;
    @FXML
    private Label applicationLabel;
    @FXML
    private Label titleLabel;
    @FXML
    private Label introLabel;
    @FXML
    private TextField accountIdField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField dateOfBirthField;
    @FXML
    private ComboBox<Gender> genderChoice;
    @FXML
    private GridPane positionGrid;
    @FXML
    private ComboBox<Position> positionChoice;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private GridPane credentialsGrid;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private ComboBox<SecurityQuestion> securityQuestionChoice;
    @FXML
    private TextField answerField;
    @FXML
    private Label messageLabel;
    @FXML
    private Button cancelButton;
    @FXML
    private Button saveButton;

    private CheckedRunnable saveAction;
    private Runnable cancelAction;

    public AccountFormController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void initialize() {
        genderChoice.getItems().setAll(Gender.values());
        positionChoice.getItems().setAll(Position.values());
        securityQuestionChoice.getItems().setAll(SecurityQuestion.values());
        dateOfBirthField.setPromptText(DisplayConfig.DATE_PROMPT);
    }

    void setUpAdmin() {
        titleLabel.setText(ADMIN_SETUP_TITLE);
        introLabel.setText(ADMIN_SETUP_INTRO);
        hide(positionGrid);
        saveButton.setText(CREATE_ACCOUNT_LABEL);
        cancelButton.setText(EXIT_LABEL);
        cancelAction = Platform::exit;
        saveAction = () -> {
            Account admin = accountService.setUpAdmin(
                accountIdField.getText(), readProfile(), passwordField.getText(), confirmPasswordField.getText(),
                securityQuestionChoice.getValue(), answerField.getText()
            );
            Alerts.showInformation(getWindow(), ADMIN_CREATED_HEADER, String.format(ADMIN_CREATED_MESSAGE_FORMAT, admin.getAccountId()));
            navigator.showLogin();
        };
    }

    void createTeacher(Account admin, Consumer<Account> onSaved) {
        hide(applicationLabel);
        titleLabel.setText(NEW_TEACHER_TITLE);
        introLabel.setText(NEW_TEACHER_INTRO);
        saveButton.setText(ADD_TEACHER_LABEL);
        cancelAction = this::closeWindow;
        saveAction = () -> {
            Account teacher = accountService.createTeacher(
                admin, accountIdField.getText(), readProfile(), passwordField.getText(),
                confirmPasswordField.getText(), securityQuestionChoice.getValue(), answerField.getText()
            );
            closeWindow();
            onSaved.accept(teacher);
        };
    }

    void editProfile(Account editor, Account account, Consumer<Account> onSaved) {
        hide(applicationLabel);
        hide(credentialsGrid);
        titleLabel.setText(String.format(EDIT_PROFILE_TITLE_FORMAT, account.getDisplayName()));
        accountIdField.setText(account.getAccountId());
        accountIdField.setDisable(true);
        Profile profile = account.getProfile();
        nameField.setText(profile.getName());
        dateOfBirthField.setText(DisplayFormats.formatDate(profile.getDateOfBirth()));
        genderChoice.setValue(profile.getGender());
        emailField.setText(profile.getEmail().orElse(""));
        phoneField.setText(profile.getPhone().orElse(""));
        if (account.getRole() == Role.TEACHER) {
            positionChoice.setValue(account.getPosition().orElse(null));
            if (!editor.isAdmin()) {
                positionChoice.setDisable(true);
                introLabel.setText(POSITION_SET_BY_ADMIN_INTRO);
            }
        } else {
            hide(positionGrid);
        }

        if (introLabel.getText() == null || introLabel.getText().isEmpty()) {
            hide(introLabel);
        }

        cancelAction = this::closeWindow;
        saveAction = () -> {
            Account updatedAccount = accountService.updateProfile(editor, account.getAccountId(), readProfile());
            closeWindow();
            onSaved.accept(updatedAccount);
        };
    }

    private ProfileInput readProfile() {
        return new ProfileInput(
            nameField.getText(), dateOfBirthField.getText(), genderChoice.getValue(), emailField.getText(), phoneField.getText(), positionChoice.getValue()
        );
    }

    @FXML
    private void save() {
        if (!runOrShowError(saveAction, messageLabel)) {
            passwordField.clear();
            confirmPasswordField.clear();
        }
    }

    @FXML
    private void cancel() {
        cancelAction.run();
    }
}
