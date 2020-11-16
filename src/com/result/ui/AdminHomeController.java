package com.result.ui;

import com.result.config.DisplayConfig;
import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Position;
import com.result.service.ApplicationServices;
import com.result.service.CourseCreditsInput;
import com.result.util.DisplayFormats;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class AdminHomeController extends HomeController {

    private static final String MOVED_AND_DELETED_STATUS_FORMAT = "Moved the courses of %s to %s and deleted the account. " + SAVED_AUTOMATICALLY_MESSAGE;
    private static final String REMOVED_STATUS_FORMAT = "Removed %s from the catalog. " + SAVED_AUTOMATICALLY_MESSAGE;
    private static final String CATALOG_HINT = "A course has theory, a lab, or both, and its credits are the two added together. Teachers choose "
        + "from this list when they add a course; a course keeps the title and credits it was added with, so changes here apply only to courses "
        + "added afterwards.";

    private static final String DELETE_TEACHER_HEADER_FORMAT = "Delete %s?";
    private static final String DELETE_TEACHER_MESSAGE = "The account will be deleted. This cannot be undone.";
    private static final String MOVE_COURSES_HEADER_FORMAT = "Delete %s?\nThe %d course(s), with all their marks, move to the teacher you choose. "
        + "Then the account is deleted. This cannot be undone.";
    private static final String MOVE_COURSES_PROMPT = "Move the courses to:";
    private static final String MOVE_AND_DELETE_ACTION = "Move Courses and Delete";
    private static final String NO_SUCCESSOR_MESSAGE_FORMAT = "%s has %d course(s), and there is no other teacher to take them over. Add a teacher first.";
    private static final String REMOVE_CATALOG_COURSE_HEADER_FORMAT = "Remove %s from the catalog?";
    private static final String REMOVE_CATALOG_COURSE_MESSAGE = "Teachers will no longer be able to add it. Courses already added keep their title "
        + "and credits.";

    @FXML
    private Button editTeacherButton;
    @FXML
    private Button resetPasswordButton;
    @FXML
    private Button resetSecurityQuestionButton;
    @FXML
    private Button deleteTeacherButton;
    @FXML
    private TableView<TeacherRow> teacherTable;
    @FXML
    private TableColumn<TeacherRow, Void> teacherNumberColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherIdColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherNameColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherPositionColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherGenderColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherBirthDateColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherAgeColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherEmailColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherPhoneColumn;
    @FXML
    private TableColumn<TeacherRow, String> teacherCoursesColumn;

    @FXML
    private TextField catalogCodeField;
    @FXML
    private TextField catalogTitleField;
    @FXML
    private CheckBox theoryCheck;
    @FXML
    private TextField theoryCreditField;
    @FXML
    private CheckBox labCheck;
    @FXML
    private TextField labCreditField;
    @FXML
    private Button updateCatalogCourseButton;
    @FXML
    private Button removeCatalogCourseButton;
    @FXML
    private TableView<CatalogCourse> catalogTable;
    @FXML
    private TableColumn<CatalogCourse, Void> catalogNumberColumn;
    @FXML
    private TableColumn<CatalogCourse, String> catalogCodeColumn;
    @FXML
    private TableColumn<CatalogCourse, String> catalogTitleColumn;
    @FXML
    private TableColumn<CatalogCourse, String> catalogTheoryColumn;
    @FXML
    private TableColumn<CatalogCourse, String> catalogLabColumn;
    @FXML
    private TableColumn<CatalogCourse, String> catalogCreditColumn;
    @FXML
    private Label catalogHintLabel;

    public AdminHomeController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @FXML
    private void initialize() {
        setUpTeacherTable();
        setUpCatalogTable();
        catalogHintLabel.setText(CATALOG_HINT);
        theoryCreditField.disableProperty().bind(theoryCheck.selectedProperty().not());
        labCreditField.disableProperty().bind(labCheck.selectedProperty().not());
        Arrays.asList(editTeacherButton, resetPasswordButton, resetSecurityQuestionButton, deleteTeacherButton)
            .forEach(button -> button.disableProperty().bind(teacherTable.getSelectionModel().selectedItemProperty().isNull()));
        Arrays.asList(updateCatalogCourseButton, removeCatalogCourseButton)
            .forEach(button -> button.disableProperty().bind(catalogTable.getSelectionModel().selectedItemProperty().isNull()));
        catalogTable.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> showCatalogCourse(selected));
    }

    @Override
    protected void loadContent() {
        reloadTeachers(null);
        reloadCatalog(null);
    }

    private void setUpTeacherTable() {
        TableColumns.showRowNumbers(teacherNumberColumn);
        teacherIdColumn.setCellValueFactory(TableColumns.textValue(row -> row.getTeacher().getAccountId()));
        teacherNameColumn.setCellValueFactory(TableColumns.textValue(row -> row.getTeacher().getName()));
        teacherPositionColumn.setCellValueFactory(TableColumns.textValue(
            row -> row.getTeacher().getPosition().map(Position::getDisplayName).orElse(DisplayConfig.NOT_APPLICABLE)
        ));
        teacherGenderColumn.setCellValueFactory(TableColumns.textValue(row -> row.getTeacher().getProfile().getGender().getDisplayName()));
        teacherBirthDateColumn.setCellValueFactory(TableColumns.textValue(
            row -> DisplayFormats.formatDate(row.getTeacher().getProfile().getDateOfBirth())
        ));
        teacherBirthDateColumn.setComparator(TableColumns.DATE_ORDER);
        teacherAgeColumn.setCellValueFactory(TableColumns.textValue(
            row -> String.valueOf(row.getTeacher().getProfile().getAge(LocalDate.now()))
        ));
        teacherAgeColumn.setComparator(TableColumns.NUMERIC_ORDER);
        teacherEmailColumn.setCellValueFactory(TableColumns.textValue(
            row -> row.getTeacher().getProfile().getEmail().orElse(DisplayConfig.NOT_APPLICABLE)
        ));
        teacherPhoneColumn.setCellValueFactory(TableColumns.textValue(
            row -> row.getTeacher().getProfile().getPhone().orElse(DisplayConfig.NOT_APPLICABLE)
        ));
        teacherCoursesColumn.setCellValueFactory(TableColumns.textValue(row -> String.valueOf(row.getCourseCount())));
        teacherCoursesColumn.setComparator(TableColumns.NUMERIC_ORDER);
    }

    private void setUpCatalogTable() {
        TableColumns.showRowNumbers(catalogNumberColumn);
        catalogCodeColumn.setCellValueFactory(TableColumns.textValue(CatalogCourse::getCode));
        catalogTitleColumn.setCellValueFactory(TableColumns.textValue(CatalogCourse::getTitle));
        catalogTheoryColumn.setCellValueFactory(TableColumns.textValue(course -> formatPartCredit(course.getCredits().getTheory())));
        catalogTheoryColumn.setComparator(TableColumns.NUMERIC_ORDER);
        catalogLabColumn.setCellValueFactory(TableColumns.textValue(course -> formatPartCredit(course.getCredits().getLab())));
        catalogLabColumn.setComparator(TableColumns.NUMERIC_ORDER);
        catalogCreditColumn.setCellValueFactory(TableColumns.textValue(course -> DisplayFormats.formatCredit(course.getCredit())));
        catalogCreditColumn.setComparator(TableColumns.NUMERIC_ORDER);
    }

    private static String formatPartCredit(BigDecimal credit) {
        return credit.signum() > 0 ? DisplayFormats.formatCredit(credit) : DisplayConfig.NOT_APPLICABLE;
    }

    private Optional<TeacherRow> getSelectedTeacher() {
        return Optional.ofNullable(teacherTable.getSelectionModel().getSelectedItem());
    }

    private void reloadTeachers(String teacherIdToSelect) {
        Map<String, Integer> courseCounts = accountService.getCourseCountsByTeacher();
        List<TeacherRow> rows = getOrShowError(() -> accountService.getTeachers(getAccount())).orElse(Collections.emptyList()).stream()
            .map(teacher -> new TeacherRow(teacher, courseCounts.getOrDefault(teacher.getAccountId(), 0)))
            .collect(Collectors.toList());
        teacherTable.getItems().setAll(rows);
        teacherTable.sort();
        if (teacherIdToSelect == null) {
            return;
        }

        rows.stream().filter(row -> row.getTeacher().getAccountId().equalsIgnoreCase(teacherIdToSelect)).findFirst().ifPresent(row -> {
            teacherTable.getSelectionModel().select(row);
            teacherTable.scrollTo(row);
        });
    }

    @FXML
    private void addTeacher() {
        navigator.openNewTeacherForm(getAccount(), teacher -> {
            reloadTeachers(teacher.getAccountId());
            showStatus(ADDED_STATUS_FORMAT, teacher.getDisplayName());
        });
    }

    @FXML
    private void editTeacher() {
        getSelectedTeacher().ifPresent(row -> navigator.openProfileForm(getAccount(), row.getTeacher(), teacher -> {
            reloadTeachers(teacher.getAccountId());
            showStatus(UPDATED_STATUS_FORMAT, teacher.getDisplayName());
        }));
    }

    @FXML
    private void resetTeacherPassword() {
        getSelectedTeacher().ifPresent(row -> navigator.openResetTeacherPassword(getAccount(), row.getTeacher()));
    }

    @FXML
    private void resetTeacherSecurityQuestion() {
        getSelectedTeacher().ifPresent(row -> navigator.openResetTeacherSecurityQuestion(getAccount(), row.getTeacher()));
    }

    @FXML
    private void deleteTeacher() {
        Optional<TeacherRow> selected = getSelectedTeacher();
        if (!selected.isPresent()) {
            return;
        }

        Account teacher = selected.get().getTeacher();
        int courseCount = selected.get().getCourseCount();
        if (courseCount == 0) {
            boolean confirmed = Alerts.confirm(
                getWindow(), String.format(DELETE_TEACHER_HEADER_FORMAT, teacher.getDisplayName()), DELETE_TEACHER_MESSAGE, DELETE_ACTION
            );
            if (confirmed && runOrShowError(() -> accountService.deleteTeacher(getAccount(), teacher.getAccountId(), null))) {
                reloadTeachers(null);
                showStatus(DELETED_STATUS_FORMAT, teacher.getDisplayName());
            }

            return;
        }

        Map<String, Account> successorsByName = teacherTable.getItems().stream()
            .map(TeacherRow::getTeacher)
            .filter(other -> !other.getAccountId().equalsIgnoreCase(teacher.getAccountId()))
            .collect(Collectors.toMap(Account::getDisplayName, Function.identity()));
        if (successorsByName.isEmpty()) {
            Alerts.showError(getWindow(), String.format(NO_SUCCESSOR_MESSAGE_FORMAT, teacher.getName(), courseCount));
            return;
        }

        List<String> choices = successorsByName.keySet().stream().sorted().collect(Collectors.toList());
        Optional<Account> successor = Alerts.choose(
            getWindow(), String.format(MOVE_COURSES_HEADER_FORMAT, teacher.getDisplayName(), courseCount), MOVE_COURSES_PROMPT, choices, MOVE_AND_DELETE_ACTION
        ).map(successorsByName::get);
        if (successor.isPresent()
            && runOrShowError(() -> accountService.deleteTeacher(getAccount(), teacher.getAccountId(), successor.get().getAccountId()))) {
            reloadTeachers(successor.get().getAccountId());
            showStatus(MOVED_AND_DELETED_STATUS_FORMAT, teacher.getDisplayName(), successor.get().getDisplayName());
        }
    }

    private void reloadCatalog(String codeToSelect) {
        List<CatalogCourse> courses = catalogService.getCourses();
        catalogTable.getItems().setAll(courses);
        catalogTable.sort();
        if (codeToSelect == null) {
            return;
        }

        courses.stream().filter(course -> course.getCode().equalsIgnoreCase(codeToSelect)).findFirst().ifPresent(course -> {
            catalogTable.getSelectionModel().select(course);
            catalogTable.scrollTo(course);
        });
    }

    private void showCatalogCourse(CatalogCourse course) {
        if (course == null) {
            return;
        }

        catalogCodeField.setText(course.getCode());
        catalogTitleField.setText(course.getTitle());
        showPart(theoryCheck, theoryCreditField, course.getCredits().getTheory());
        showPart(labCheck, labCreditField, course.getCredits().getLab());
    }

    private static void showPart(CheckBox partCheck, TextField creditField, BigDecimal credit) {
        partCheck.setSelected(credit.signum() > 0);
        creditField.setText(credit.signum() > 0 ? DisplayFormats.formatCredit(credit) : "");
    }

    private CourseCreditsInput readCredits() {
        return new CourseCreditsInput(theoryCheck.isSelected(), theoryCreditField.getText(), labCheck.isSelected(), labCreditField.getText());
    }

    @FXML
    private void addCatalogCourse() {
        getOrShowError(() -> catalogService.addCourse(getAccount(), catalogCodeField.getText(), catalogTitleField.getText(), readCredits()))
            .ifPresent(course -> {
                reloadCatalog(course.getCode());
                showStatus(ADDED_STATUS_FORMAT, course);
            });
    }

    /**
     * Saves the title and credits of the selected catalog course. The code cannot change, so the selected course's code is used.
     */
    @FXML
    private void updateCatalogCourse() {
        CatalogCourse selected = catalogTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        getOrShowError(() -> catalogService.updateCourse(getAccount(), selected.getCode(), catalogTitleField.getText(), readCredits()))
            .ifPresent(course -> {
                reloadCatalog(course.getCode());
                showStatus(UPDATED_STATUS_FORMAT, course);
            });
    }

    @FXML
    private void removeCatalogCourse() {
        CatalogCourse selected = catalogTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        boolean confirmed = Alerts.confirm(
            getWindow(), String.format(REMOVE_CATALOG_COURSE_HEADER_FORMAT, selected), REMOVE_CATALOG_COURSE_MESSAGE, REMOVE_ACTION
        );
        if (confirmed && runOrShowError(() -> catalogService.removeCourse(getAccount(), selected.getCode()))) {
            clearCatalogForm();
            reloadCatalog(null);
            showStatus(REMOVED_STATUS_FORMAT, selected);
        }
    }

    @FXML
    private void clearCatalogForm() {
        catalogTable.getSelectionModel().clearSelection();
        catalogCodeField.clear();
        catalogTitleField.clear();
        theoryCheck.setSelected(false);
        theoryCreditField.clear();
        labCheck.setSelected(false);
        labCreditField.clear();
        catalogCodeField.requestFocus();
    }

    @FXML
    private void showStudentResults() {
        navigator.openStudentResults("");
    }

    private static final class TeacherRow {

        private final Account teacher;
        private final int courseCount;

        TeacherRow(Account teacher, int courseCount) {
            this.teacher = teacher;
            this.courseCount = courseCount;
        }

        Account getTeacher() {
            return teacher;
        }

        int getCourseCount() {
            return courseCount;
        }
    }
}
