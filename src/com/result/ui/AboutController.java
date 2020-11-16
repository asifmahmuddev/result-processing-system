package com.result.ui;

import com.result.config.DisplayConfig;
import com.result.service.ApplicationServices;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public final class AboutController extends FxmlController {

    private static final String VERSION_FORMAT = "Version %s";

    @FXML
    private VBox root;
    @FXML
    private Label nameLabel;
    @FXML
    private Label versionLabel;
    @FXML
    private Label descriptionLabel;
    @FXML
    private Label licenseLabel;

    public AboutController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void initialize() {
        nameLabel.setText(DisplayConfig.APPLICATION_NAME);
        versionLabel.setText(String.format(VERSION_FORMAT, DisplayConfig.VERSION));
        descriptionLabel.setText(DisplayConfig.DESCRIPTION);
        licenseLabel.setText(DisplayConfig.LICENSE_NOTICE);
    }
}
