package com.result.ui;

import com.result.model.Account;
import com.result.model.Position;
import com.result.service.ApplicationServices;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

/**
 * Base class of the views shown after logging in: the admin's home and the teacher's grade sheet, which share the signed-in line, the status line, and some
 * menu items.
 */
abstract class HomeController extends FxmlController {

    protected static final String SAVED_AUTOMATICALLY_MESSAGE = "All changes are saved automatically.";
    protected static final String ADDED_STATUS_FORMAT = "Added %s. " + SAVED_AUTOMATICALLY_MESSAGE;
    protected static final String UPDATED_STATUS_FORMAT = "Updated %s. " + SAVED_AUTOMATICALLY_MESSAGE;
    protected static final String DELETED_STATUS_FORMAT = "Deleted %s. " + SAVED_AUTOMATICALLY_MESSAGE;
    protected static final String DELETE_ACTION = "Delete";
    protected static final String REMOVE_ACTION = "Remove";

    private static final String SIGNED_IN_FORMAT = "Signed in as %s (%s)";

    @FXML
    private BorderPane root;
    @FXML
    private Label accountLabel;
    @FXML
    private Label statusLabel;

    private Account account;

    protected HomeController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    void open(Account signedInAccount) {
        account = signedInAccount;
        showAccount();
        statusLabel.setText(SAVED_AUTOMATICALLY_MESSAGE);
        loadContent();
    }

    /**
     * Fills the view from the database once the signed-in account is known.
     */
    protected abstract void loadContent();

    protected Account getAccount() {
        return account;
    }

    protected void showStatus(String format, Object... values) {
        statusLabel.setText(String.format(format, values));
    }

    private void showAccount() {
        String title = account.getPosition().map(Position::getDisplayName).orElse(account.getRole().getDisplayName());
        accountLabel.setText(String.format(SIGNED_IN_FORMAT, account.getName(), title));
    }

    @FXML
    private void editOwnProfile() {
        navigator.openProfileForm(account, account, updatedAccount -> {
            account = updatedAccount;
            showAccount();
            showStatus(UPDATED_STATUS_FORMAT, account.getDisplayName());
        });
    }

    @FXML
    private void changeOwnPassword() {
        navigator.openChangePassword(account);
    }

    @FXML
    private void changeOwnSecurityQuestion() {
        navigator.openChangeSecurityQuestion(account);
    }

    @FXML
    private void showAbout() {
        navigator.openAbout();
    }

    @FXML
    private void logOut() {
        navigator.showLogin();
    }

    @FXML
    private void exit() {
        Platform.exit();
    }
}
