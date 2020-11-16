package com.result.ui;

import com.result.exception.ValidationException;
import com.result.service.AccountService;
import com.result.service.ApplicationServices;
import com.result.service.CatalogService;
import com.result.service.CourseService;
import com.result.service.ResultService;
import com.result.util.CheckedRunnable;
import com.result.util.CheckedSupplier;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Base class of the controllers of the FXML views. Navigator creates each controller by reflection, through a public constructor with these parameters.
 */
public abstract class FxmlController {

    // Shared by the views that change or reset a password.
    protected static final String PASSWORD_CHANGED_HEADER = "Password changed";

    protected final AccountService accountService;
    protected final CatalogService catalogService;
    protected final CourseService courseService;
    protected final ResultService resultService;
    protected final Navigator navigator;

    protected FxmlController(ApplicationServices services, Navigator navigator) {
        this.accountService = services.getAccountService();
        this.catalogService = services.getCatalogService();
        this.courseService = services.getCourseService();
        this.resultService = services.getResultService();
        this.navigator = navigator;
    }

    /**
     * Returns the root node of the view, which is used to find its window.
     */
    protected abstract Node getRoot();

    protected Window getWindow() {
        return getRoot().getScene().getWindow();
    }

    /**
     * Closes the window that shows this view. The Close and Cancel buttons of the secondary windows call it directly.
     */
    @FXML
    protected void closeWindow() {
        ((Stage) getWindow()).close();
    }

    /**
     * Hides the node and gives its space to the nodes around it.
     */
    protected static void hide(Node node) {
        node.setVisible(false);
        node.setManaged(false);
    }

    protected boolean runOrShowError(CheckedRunnable work) {
        return getOrShowError(() -> {
            work.run();
            return Boolean.TRUE;
        }).isPresent();
    }

    protected <T> Optional<T> getOrShowError(CheckedSupplier<T> work) {
        try {
            return Optional.ofNullable(work.get());
        } catch (ValidationException e) {
            Alerts.showError(getWindow(), e.getMessage());
            return Optional.empty();
        }
    }

    protected boolean runOrShowError(CheckedRunnable work, Label messageLabel) {
        return getOrShowError(() -> {
            work.run();
            return Boolean.TRUE;
        }, messageLabel).isPresent();
    }

    protected <T> Optional<T> getOrShowError(CheckedSupplier<T> work, Label messageLabel) {
        try {
            T result = work.get();
            messageLabel.setText("");
            return Optional.ofNullable(result);
        } catch (ValidationException e) {
            messageLabel.setText(e.getMessage());
            return Optional.empty();
        }
    }
}
