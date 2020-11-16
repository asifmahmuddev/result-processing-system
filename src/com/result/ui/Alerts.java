package com.result.ui;

import com.result.config.DisplayConfig;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.util.List;
import java.util.Optional;

public final class Alerts {

    private Alerts() {}

    public static void showError(Window owner, String message) {
        createAlert(AlertType.ERROR, owner, null, message).showAndWait();
    }

    public static void showInformation(Window owner, String header, String message) {
        createAlert(AlertType.INFORMATION, owner, header, message).showAndWait();
    }

    public static boolean confirm(Window owner, String header, String message, String actionLabel) {
        Alert alert = createAlert(AlertType.CONFIRMATION, owner, header, message);
        ButtonType action = new ButtonType(actionLabel, ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(action, ButtonType.CANCEL);
        return alert.showAndWait().filter(action::equals).isPresent();
    }

    /**
     * Asks the user to pick one of the choices. Returns an empty result when the user cancels.
     */
    public static Optional<String> choose(Window owner, String header, String prompt, List<String> choices, String actionLabel) {
        ChoiceDialog<String> dialog = new ChoiceDialog<>(choices.get(0), choices);
        if (owner != null) {
            dialog.initOwner(owner);
        }

        dialog.setTitle(DisplayConfig.APPLICATION_NAME);
        dialog.setHeaderText(header);
        dialog.setContentText(prompt);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.OK)).setText(actionLabel);
        return dialog.showAndWait();
    }

    private static Alert createAlert(AlertType type, Window owner, String header, String message) {
        Alert alert = new Alert(type, message);
        if (owner != null) {
            alert.initOwner(owner);
        }

        alert.setTitle(DisplayConfig.APPLICATION_NAME);
        alert.setHeaderText(header);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert;
    }
}
