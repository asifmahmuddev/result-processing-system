package com.result;

import com.result.config.DisplayConfig;
import com.result.config.StorageConfig;
import com.result.exception.DataAccessException;
import com.result.repository.Database;
import com.result.security.HashedSecret;
import com.result.service.ApplicationServices;
import com.result.ui.Alerts;
import com.result.ui.Navigator;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.util.concurrent.CompletableFuture;

public class ResultApplication extends Application {

    private static final String UNEXPECTED_ERROR_MESSAGE_FORMAT = "Something went wrong: %s";

    private Database database;

    @Override
    public void start(Stage stage) {
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            Platform.runLater(() -> Alerts.showError(stage.isShowing() ? stage : null, describe(error)));
        });
        try {
            database = Database.open(StorageConfig.DATABASE_FILE);
        } catch (DataAccessException e) {
            Alerts.showError(null, e.getMessage());
            Platform.exit();
            return;
        }

        CompletableFuture.runAsync(HashedSecret::warmUp);
        Navigator navigator = new Navigator(stage, ApplicationServices.create(database));
        stage.setTitle(DisplayConfig.APPLICATION_NAME);
        navigator.showStart();
        stage.show();
    }

    @Override
    public void stop() {
        if (database != null) {
            database.close();
        }
    }

    /**
     * Describes the error's root cause, or the first database error in its chain of causes, by its message or, without one, by its type.
     */
    private static String describe(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && !(cause instanceof DataAccessException)) {
            cause = cause.getCause();
        }

        return String.format(UNEXPECTED_ERROR_MESSAGE_FORMAT, cause.getMessage() == null ? cause.toString() : cause.getMessage());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
