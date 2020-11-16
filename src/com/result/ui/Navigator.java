package com.result.ui;

import com.result.config.DisplayConfig;
import com.result.model.Account;
import com.result.model.Course;
import com.result.service.ApplicationServices;
import com.result.service.PasswordRecovery;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.function.Consumer;

public final class Navigator {

    private static final String LOGIN_VIEW = "Login.fxml";
    private static final String ACCOUNT_FORM_VIEW = "AccountForm.fxml";
    private static final String FORGOT_PASSWORD_VIEW = "ForgotPassword.fxml";
    private static final String RESET_PASSWORD_VIEW = "ResetPassword.fxml";
    private static final String ADMIN_HOME_VIEW = "AdminHome.fxml";
    private static final String GRADE_SHEET_VIEW = "GradeSheet.fxml";
    private static final String CHANGE_PASSWORD_VIEW = "ChangePassword.fxml";
    private static final String SECURITY_QUESTION_VIEW = "SecurityQuestion.fxml";
    private static final String COURSE_FORM_VIEW = "CourseForm.fxml";
    private static final String STUDENT_RESULTS_VIEW = "StudentResults.fxml";
    private static final String COURSE_STATISTICS_VIEW = "CourseStatistics.fxml";
    private static final String ABOUT_VIEW = "About.fxml";

    private static final String NEW_TEACHER_TITLE = "Add Teacher";
    private static final String PROFILE_TITLE = "Profile";
    private static final String PASSWORD_TITLE = "Password";
    private static final String SECURITY_QUESTION_TITLE = "Security Question";
    private static final String COURSE_TITLE = "Course";
    private static final String STUDENT_RESULTS_TITLE = "Student Results";
    private static final String COURSE_STATISTICS_TITLE = "Course Statistics";
    private static final String ABOUT_TITLE = "About";

    private final Stage stage;
    private final ApplicationServices services;

    public Navigator(Stage stage, ApplicationServices services) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.services = Objects.requireNonNull(services, "services");
    }

    public void showStart() {
        if (services.getAccountService().needsAdminSetup()) {
            this.<AccountFormController>showForm(ACCOUNT_FORM_VIEW, AccountFormController::setUpAdmin);
        } else {
            showLogin();
        }
    }

    public void showLogin() {
        showForm(LOGIN_VIEW, controller -> {});
    }

    public void showForgotPassword() {
        showForm(FORGOT_PASSWORD_VIEW, controller -> {});
    }

    public void showResetPassword(PasswordRecovery recovery) {
        this.<ResetPasswordController>showForm(RESET_PASSWORD_VIEW, controller -> controller.setRecovery(recovery));
    }

    public void showHome(Account account) {
        this.<HomeController>showMainView(account.isAdmin() ? ADMIN_HOME_VIEW : GRADE_SHEET_VIEW, controller -> controller.open(account));
    }

    public void openNewTeacherForm(Account admin, Consumer<Account> onSaved) {
        this.<AccountFormController>openWindow(ACCOUNT_FORM_VIEW, NEW_TEACHER_TITLE, true, controller -> controller.createTeacher(admin, onSaved));
    }

    public void openProfileForm(Account editor, Account account, Consumer<Account> onSaved) {
        this.<AccountFormController>openWindow(ACCOUNT_FORM_VIEW, PROFILE_TITLE, true, controller -> controller.editProfile(editor, account, onSaved));
    }

    public void openChangePassword(Account account) {
        this.<ChangePasswordController>openWindow(CHANGE_PASSWORD_VIEW, PASSWORD_TITLE, true, controller -> controller.changeOwn(account));
    }

    public void openResetTeacherPassword(Account admin, Account teacher) {
        this.<ChangePasswordController>openWindow(CHANGE_PASSWORD_VIEW, PASSWORD_TITLE, true, controller -> controller.resetForTeacher(admin, teacher));
    }

    public void openChangeSecurityQuestion(Account account) {
        this.<SecurityQuestionController>openWindow(SECURITY_QUESTION_VIEW, SECURITY_QUESTION_TITLE, true, controller -> controller.changeOwn(account));
    }

    public void openResetTeacherSecurityQuestion(Account admin, Account teacher) {
        this.<SecurityQuestionController>openWindow(
            SECURITY_QUESTION_VIEW, SECURITY_QUESTION_TITLE, true, controller -> controller.resetForTeacher(admin, teacher)
        );
    }

    /**
     * Opens the course form to add a course, or to edit the given course when it is not null.
     */
    public void openCourseForm(Account teacher, Course course, Consumer<Course> onSaved) {
        this.<CourseFormController>openWindow(COURSE_FORM_VIEW, COURSE_TITLE, true, controller -> controller.open(teacher, course, onSaved));
    }

    public void openStudentResults(String studentId) {
        this.<StudentResultsController>openWindow(STUDENT_RESULTS_VIEW, STUDENT_RESULTS_TITLE, false, controller -> controller.search(studentId));
    }

    public void openCourseStatistics(Course course) {
        this.<CourseStatisticsController>openWindow(COURSE_STATISTICS_VIEW, COURSE_STATISTICS_TITLE, false, controller -> controller.show(course));
    }

    public void openAbout() {
        openWindow(ABOUT_VIEW, ABOUT_TITLE, true, controller -> {});
    }

    /**
     * Replaces the main window's content with a small form and fits the window to it.
     */
    private <C> void showForm(String viewFile, Consumer<C> setUp) {
        LoadedView<C> view = load(viewFile);
        setUp.accept(view.controller);
        stage.setMaximized(false);
        stage.setMinWidth(0);
        stage.setMinHeight(0);
        stage.setScene(createScene(view.root));
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    /**
     * Replaces the main window's content with a full view and gives the window its working size.
     */
    private <C> void showMainView(String viewFile, Consumer<C> setUp) {
        LoadedView<C> view = load(viewFile);
        setUp.accept(view.controller);
        stage.setMaximized(false);
        stage.setScene(createScene(view.root));
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setMinWidth(Math.min(DisplayConfig.MAIN_WINDOW_MINIMUM_WIDTH, screen.getWidth()));
        stage.setMinHeight(Math.min(DisplayConfig.MAIN_WINDOW_MINIMUM_HEIGHT, screen.getHeight()));
        stage.setWidth(Math.min(DisplayConfig.MAIN_WINDOW_WIDTH, screen.getWidth()));
        stage.setHeight(Math.min(DisplayConfig.MAIN_WINDOW_HEIGHT, screen.getHeight()));
        stage.centerOnScreen();
    }

    private <C> void openWindow(String viewFile, String title, boolean modal, Consumer<C> setUp) {
        LoadedView<C> view = load(viewFile);
        Stage window = new Stage();
        window.initOwner(stage);
        if (modal) {
            window.initModality(Modality.WINDOW_MODAL);
            window.setResizable(false);
        }

        window.setTitle(String.format(DisplayConfig.WINDOW_TITLE_FORMAT, DisplayConfig.APPLICATION_NAME, title));
        window.setScene(createScene(view.root));
        setUp.accept(view.controller);
        window.show();
    }

    private <C> LoadedView<C> load(String viewFile) {
        FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(viewFile));
        loader.setControllerFactory(this::createController);
        try {
            Parent root = loader.load();
            C controller = loader.getController();
            return new LoadedView<>(root, controller);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load " + viewFile, e);
        }
    }

    private Object createController(Class<?> controllerType) {
        try {
            return controllerType.getConstructor(ApplicationServices.class, Navigator.class).newInstance(services, this);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create " + controllerType.getName(), e);
        }
    }

    private static Scene createScene(Parent root) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Navigator.class.getResource(DisplayConfig.STYLESHEET).toExternalForm());
        return scene;
    }

    private static final class LoadedView<C> {

        private final Parent root;
        private final C controller;

        LoadedView(Parent root, C controller) {
            this.root = root;
            this.controller = controller;
        }
    }
}
