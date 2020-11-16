package com.result.ui;

import com.result.config.AcademicConfig;
import com.result.config.DisplayConfig;
import com.result.config.StorageConfig;
import com.result.model.Course;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Semester;
import com.result.model.Student;
import com.result.report.GradeSheetCsvExporter;
import com.result.service.ApplicationServices;
import com.result.util.DisplayFormats;
import javafx.application.Platform;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumn.CellEditEvent;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.MouseButton;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class GradeSheetController extends HomeController {

    private static final String REMOVED_STATUS_FORMAT = "Removed %s. " + SAVED_AUTOMATICALLY_MESSAGE;
    private static final String EXPORTED_STATUS_FORMAT = "Exported the grade sheet to %s.";

    private static final String STUDENTS_TITLE = "Students";
    private static final String STUDENTS_IN_COURSE_TITLE_FORMAT = "Students in %s - %s";
    private static final String NO_COURSE_SELECTED_PLACEHOLDER = "Select a course to see its students.";
    private static final String NO_STUDENTS_PLACEHOLDER = "No students yet. Enter a student ID and name above, then choose Add Student.";
    private static final String EDITING_HINT = "Double-click a name, mark, or special grade to change it, then press Enter. Leave a mark blank to remove it.";
    private static final String SPECIAL_GRADES_HINT_FORMAT = "%s Special grades: %s.";

    private static final String MARK_SCHEME_FORMAT = "Marks: %s. Extra marks are a bonus, and the total is at most %s.";
    private static final String QUIZZES_DESCRIPTION_FORMAT = "average of the best %d of %d quizzes, each out of %d";
    private static final String ALL_QUIZZES_DESCRIPTION_FORMAT = "average of %d quiz(zes), each out of %d";
    private static final String PART_DESCRIPTION_FORMAT = "%s out of %d";
    private static final String EXTRA_DESCRIPTION_FORMAT = "Extra up to %d";
    // Two-line column headers, split with a line feed so that the text is the same on every platform.
    private static final String QUIZZES_HEADER_FORMAT = "Quizzes\nout of %d";
    private static final String QUIZ_MARK_HEADER_FORMAT = "Best %d\naverage";
    private static final String ALL_QUIZZES_MARK_HEADER = "Average";
    private static final String PART_HEADER_FORMAT = "%s\nout of %d";
    private static final String EXTRA_HEADER_FORMAT = "%s\nup to %d";
    private static final String CENTERED_STYLE = "centered";
    private static final String CALCULATED_STYLE = "calculated";

    private static final double QUIZ_COLUMN_WIDTH = 40;
    private static final double QUIZ_MARK_COLUMN_WIDTH = 60;
    private static final double PART_COLUMN_WIDTH = 76;
    // Room for the table's border and its vertical scroll bar.
    private static final double TABLE_EDGE_ALLOWANCE = 18;

    private static final String DELETE_COURSE_HEADER_FORMAT = "Delete %s?";
    private static final String DELETE_COURSE_MESSAGE_FORMAT = "The course and the marks of its %d student(s) will be deleted. This cannot be undone.";
    private static final String REMOVE_STUDENT_HEADER_FORMAT = "Remove %s?";
    private static final String REMOVE_STUDENT_MESSAGE_FORMAT = "The student's marks in %s will be deleted. This cannot be undone.";
    private static final String EXPORT_DIALOG_TITLE = "Export Grade Sheet";
    private static final String EXPORT_FAILED_MESSAGE_FORMAT = "The grade sheet could not be saved to %s: %s";

    @FXML
    private MenuItem exportMenuItem;
    @FXML
    private MenuItem statisticsMenuItem;
    @FXML
    private MenuItem editCourseMenuItem;
    @FXML
    private MenuItem deleteCourseMenuItem;

    @FXML
    private Button editCourseButton;
    @FXML
    private Button deleteCourseButton;
    @FXML
    private TableView<CourseRow> courseTable;
    @FXML
    private TableColumn<CourseRow, Void> courseNumberColumn;
    @FXML
    private TableColumn<CourseRow, String> courseCodeColumn;
    @FXML
    private TableColumn<CourseRow, String> courseTitleColumn;
    @FXML
    private TableColumn<CourseRow, String> courseCreditColumn;
    @FXML
    private TableColumn<CourseRow, String> courseSectionColumn;
    @FXML
    private TableColumn<CourseRow, Semester> courseSemesterColumn;
    @FXML
    private TableColumn<CourseRow, String> courseStudentsColumn;

    @FXML
    private Label studentsTitle;
    @FXML
    private Label markSchemeLabel;
    @FXML
    private Label studentPlaceholder;
    @FXML
    private Label editingHintLabel;
    @FXML
    private Button statisticsButton;
    @FXML
    private Button exportButton;
    @FXML
    private TextField studentIdField;
    @FXML
    private TextField studentNameField;
    @FXML
    private Button addStudentButton;
    @FXML
    private Button removeStudentButton;
    @FXML
    private TableView<GradeSheetEntry> studentTable;
    @FXML
    private TableColumn<GradeSheetEntry, Void> studentNumberColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> studentIdColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> studentNameColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> marksColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> totalColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> specialGradeColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> gradeColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> gradePointColumn;
    @FXML
    private TableColumn<GradeSheetEntry, String> cgpaColumn;

    public GradeSheetController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @FXML
    private void initialize() {
        editingHintLabel.setText(String.format(SPECIAL_GRADES_HINT_FORMAT, EDITING_HINT, describeSpecialGrades()));
        setUpCourseTable();
        setUpStudentTable();

        BooleanBinding noCourseSelected = courseTable.getSelectionModel().selectedItemProperty().isNull();
        List<Node> courseControls =
            Arrays.asList(editCourseButton, deleteCourseButton, statisticsButton, exportButton, studentIdField, studentNameField, addStudentButton);
        courseControls.forEach(control -> control.disableProperty().bind(noCourseSelected));
        Arrays.asList(exportMenuItem, statisticsMenuItem, editCourseMenuItem, deleteCourseMenuItem)
            .forEach(item -> item.disableProperty().bind(noCourseSelected));
        removeStudentButton.disableProperty().bind(studentTable.getSelectionModel().selectedItemProperty().isNull());

        courseTable.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> showCourse(selected));
        studentTable.widthProperty().addListener((observable, previous, width) -> fitStudentColumns());
        showCourse(null);
    }

    @Override
    protected void loadContent() {
        reloadCourses(null);
    }

    private static String describeSpecialGrades() {
        return LetterGrade.getTeacherAssignableGrades().stream()
            .map(grade -> grade.getSymbol() + " " + grade.getDescription())
            .collect(Collectors.joining(", "));
    }

    private static String describeMarkScheme(MarkScheme scheme) {
        List<String> parts = new ArrayList<>();
        if (scheme.hasQuizzes()) {
            int quizMaximum = scheme.getMaximum(MarkComponent.QUIZ);
            parts.add(scheme.getCountedQuizCount() == scheme.getQuizCount()
                ? String.format(ALL_QUIZZES_DESCRIPTION_FORMAT, scheme.getQuizCount(), quizMaximum)
                : String.format(QUIZZES_DESCRIPTION_FORMAT, scheme.getCountedQuizCount(), scheme.getQuizCount(), quizMaximum));
        }

        for (MarkItem item : scheme.getItems()) {
            if (item.getComponent() == MarkComponent.EXTRA) {
                parts.add(String.format(EXTRA_DESCRIPTION_FORMAT, scheme.getMaximum(MarkComponent.EXTRA)));
            } else if (!item.isQuiz()) {
                parts.add(String.format(PART_DESCRIPTION_FORMAT, item.getLabel(), scheme.getMaximum(item.getComponent())));
            }
        }

        return String.format(MARK_SCHEME_FORMAT, String.join("; ", parts), DisplayFormats.formatNumber(AcademicConfig.MAXIMUM_TOTAL_MARKS));
    }

    private void setUpCourseTable() {
        TableColumns.showRowNumbers(courseNumberColumn);
        courseCodeColumn.setCellValueFactory(TableColumns.textValue(row -> row.getCourse().getCode()));
        courseTitleColumn.setCellValueFactory(TableColumns.textValue(row -> row.getCourse().getTitle()));
        courseCreditColumn.setCellValueFactory(TableColumns.textValue(row -> DisplayFormats.formatCreditSum(row.getCourse().getCredits())));
        courseCreditColumn.setComparator(TableColumns.NUMERIC_ORDER);
        courseSectionColumn.setCellValueFactory(TableColumns.textValue(row -> String.valueOf(row.getCourse().getSection())));
        courseSectionColumn.setComparator(TableColumns.NUMERIC_ORDER);
        courseSemesterColumn.setCellValueFactory(TableColumns.objectValue(row -> row.getCourse().getSemester()));
        courseStudentsColumn.setCellValueFactory(TableColumns.textValue(row -> String.valueOf(row.getStudentCount())));
        courseStudentsColumn.setComparator(TableColumns.NUMERIC_ORDER);
        courseTable.setRowFactory(table -> {
            TableRow<CourseRow> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) {
                    editCourse();
                }
            });
            return row;
        });
    }

    private void setUpStudentTable() {
        TableColumns.showRowNumbers(studentNumberColumn);
        studentIdColumn.setCellValueFactory(TableColumns.textValue(GradeSheetEntry::getStudentId));
        studentNameColumn.setCellValueFactory(TableColumns.textValue(entry -> entry.getStudent().getName()));
        studentNameColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        studentNameColumn.setOnEditCommit(this::commitName);

        totalColumn.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatNumber(entry.getTotal())));
        totalColumn.setComparator(TableColumns.NUMERIC_ORDER);

        specialGradeColumn.setCellValueFactory(TableColumns.textValue(
            entry -> entry.getEnrollment().getSpecialGrade().map(LetterGrade::getSymbol).orElse(DisplayConfig.NOT_APPLICABLE)
        ));
        specialGradeColumn.setCellFactory(ComboBoxTableCell.forTableColumn(createSpecialGradeChoices()));
        specialGradeColumn.setOnEditCommit(this::commitSpecialGrade);

        gradeColumn.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatGrade(entry.getGrade())));
        gradeColumn.setComparator(TableColumns.GRADE_ORDER);
        gradePointColumn.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatGradePoint(entry.getGrade())));
        gradePointColumn.setComparator(TableColumns.NUMERIC_ORDER);
        cgpaColumn.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatCgpa(entry.getCgpa())));
        cgpaColumn.setComparator(TableColumns.NUMERIC_ORDER);
    }

    /**
     * Rebuilds the mark columns for the course's scheme: the quizzes and their average under one heading, then every other part it uses.
     */
    private void showMarkColumns(MarkScheme scheme) {
        List<TableColumn<GradeSheetEntry, String>> columns = new ArrayList<>();
        if (scheme.hasQuizzes()) {
            TableColumn<GradeSheetEntry, String> quizzesColumn =
                new TableColumn<>(String.format(QUIZZES_HEADER_FORMAT, scheme.getMaximum(MarkComponent.QUIZ)));
            quizzesColumn.setSortable(false);
            for (MarkItem item : scheme.getItems()) {
                if (item.isQuiz()) {
                    quizzesColumn.getColumns().add(createMarkColumn(item, item.getShortLabel(), QUIZ_COLUMN_WIDTH));
                }
            }

            String quizMarkHeader = scheme.getCountedQuizCount() == scheme.getQuizCount()
                ? ALL_QUIZZES_MARK_HEADER
                : String.format(QUIZ_MARK_HEADER_FORMAT, scheme.getCountedQuizCount());
            TableColumn<GradeSheetEntry, String> quizMarkColumn = new TableColumn<>(quizMarkHeader);
            quizMarkColumn.setEditable(false);
            quizMarkColumn.getStyleClass().addAll(CENTERED_STYLE, CALCULATED_STYLE);
            quizMarkColumn.setMinWidth(QUIZ_MARK_COLUMN_WIDTH);
            quizMarkColumn.setPrefWidth(QUIZ_MARK_COLUMN_WIDTH);
            quizMarkColumn.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatNumber(entry.getQuizMark())));
            quizMarkColumn.setComparator(TableColumns.NUMERIC_ORDER);
            quizzesColumn.getColumns().add(quizMarkColumn);
            columns.add(quizzesColumn);
        }

        for (MarkItem item : scheme.getItems()) {
            if (!item.isQuiz()) {
                String headerFormat = item.getComponent() == MarkComponent.EXTRA ? EXTRA_HEADER_FORMAT : PART_HEADER_FORMAT;
                String header = String.format(headerFormat, item.getLabel(), scheme.getMaximum(item.getComponent()));
                columns.add(createMarkColumn(item, header, PART_COLUMN_WIDTH));
            }
        }

        replaceMarksColumn(columns);
    }

    /**
     * Puts a new Marks column with these columns under it in place of the old one. The table draws the headers of columns added to a column
     * it already shows only when the column itself is new.
     */
    private void replaceMarksColumn(List<TableColumn<GradeSheetEntry, String>> columns) {
        TableColumn<GradeSheetEntry, String> newMarksColumn = new TableColumn<>(marksColumn.getText());
        newMarksColumn.setSortable(false);
        newMarksColumn.getColumns().setAll(columns);
        studentTable.getColumns().set(studentTable.getColumns().indexOf(marksColumn), newMarksColumn);
        marksColumn = newMarksColumn;
        fitStudentColumns();
    }

    private TableColumn<GradeSheetEntry, String> createMarkColumn(MarkItem item, String header, double width) {
        TableColumn<GradeSheetEntry, String> column = new TableColumn<>(header);
        column.getStyleClass().add(CENTERED_STYLE);
        column.setMinWidth(width);
        column.setPrefWidth(width);
        column.setCellValueFactory(TableColumns.textValue(entry -> DisplayFormats.formatNumber(entry.getMarks().getMark(item))));
        column.setCellFactory(TextFieldTableCell.forTableColumn());
        column.setComparator(TableColumns.NUMERIC_ORDER);
        column.setOnEditCommit(event -> commitMark(event, item));
        return column;
    }

    /**
     * Fits the columns to the table's width while they fit, and lets the table scroll sideways when a course has too many to fit.
     */
    private void fitStudentColumns() {
        double minimumWidth = studentTable.getVisibleLeafColumns().stream().mapToDouble(TableColumn::getMinWidth).sum();
        boolean columnsFit = minimumWidth + TABLE_EDGE_ALLOWANCE <= studentTable.getWidth();
        studentTable.setColumnResizePolicy(columnsFit ? TableView.CONSTRAINED_RESIZE_POLICY : TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    /**
     * Returns a dash for the calculated grade, followed by each grade a teacher can give.
     */
    private static ObservableList<String> createSpecialGradeChoices() {
        ObservableList<String> choices = FXCollections.observableArrayList(DisplayConfig.NOT_APPLICABLE);
        LetterGrade.getTeacherAssignableGrades().forEach(grade -> choices.add(grade.getSymbol()));
        return choices;
    }

    private Optional<Course> getSelectedCourse() {
        return Optional.ofNullable(courseTable.getSelectionModel().getSelectedItem()).map(CourseRow::getCourse);
    }

    private long getSelectedCourseId() {
        return getSelectedCourse().map(Course::getId).orElse(-1L);
    }

    private void showCourse(CourseRow row) {
        if (row == null) {
            studentsTitle.setText(STUDENTS_TITLE);
            markSchemeLabel.setText("");
            studentPlaceholder.setText(NO_COURSE_SELECTED_PLACEHOLDER);
            replaceMarksColumn(Collections.emptyList());
            studentTable.getItems().clear();
            return;
        }

        Course course = row.getCourse();
        studentsTitle.setText(String.format(STUDENTS_IN_COURSE_TITLE_FORMAT, course.getDisplayName(), course.getTitle()));
        markSchemeLabel.setText(describeMarkScheme(course.getMarkScheme()));
        studentPlaceholder.setText(NO_STUDENTS_PLACEHOLDER);
        showMarkColumns(course.getMarkScheme());
        reloadStudents();
    }

    private void reloadCourses(Long courseIdToSelect) {
        Map<Long, Integer> studentCounts = courseService.getStudentCountsByCourse();
        List<CourseRow> rows = courseService.getCourses(getAccount()).stream()
            .map(course -> new CourseRow(course, studentCounts.getOrDefault(course.getId(), 0)))
            .collect(Collectors.toList());
        courseTable.getItems().setAll(rows);
        courseTable.sort();
        if (courseIdToSelect == null) {
            return;
        }

        rows.stream().filter(row -> row.getCourse().getId() == courseIdToSelect).findFirst().ifPresent(row -> {
            courseTable.getSelectionModel().select(row);
            courseTable.scrollTo(row);
        });
    }

    @FXML
    private void addCourse() {
        navigator.openCourseForm(getAccount(), null, course -> {
            reloadCourses(course.getId());
            showStatus(ADDED_STATUS_FORMAT, course.getDisplayName());
        });
    }

    @FXML
    private void editCourse() {
        getSelectedCourse().ifPresent(selected -> navigator.openCourseForm(getAccount(), selected, course -> {
            courseTable.getSelectionModel().clearSelection();
            reloadCourses(course.getId());
            showStatus(UPDATED_STATUS_FORMAT, course.getDisplayName());
        }));
    }

    @FXML
    private void deleteCourse() {
        CourseRow row = courseTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }

        Course course = row.getCourse();
        boolean confirmed = Alerts.confirm(
            getWindow(), String.format(DELETE_COURSE_HEADER_FORMAT, course.getDisplayName()),
            String.format(DELETE_COURSE_MESSAGE_FORMAT, row.getStudentCount()), DELETE_ACTION
        );
        if (confirmed && runOrShowError(() -> courseService.deleteCourse(getAccount(), course.getId()))) {
            reloadCourses(null);
            showStatus(DELETED_STATUS_FORMAT, course.getDisplayName());
        }
    }

    private void reloadStudents() {
        Optional<Course> course = getSelectedCourse();
        if (!course.isPresent()) {
            studentTable.getItems().clear();
            return;
        }

        studentTable.getItems().setAll(resultService.getGradeSheet(course.get()));
        studentTable.sort();
    }

    private void selectStudent(String studentId) {
        studentTable.getItems().stream().filter(entry -> entry.getStudentId().equalsIgnoreCase(studentId)).findFirst().ifPresent(entry -> {
            studentTable.getSelectionModel().select(entry);
            studentTable.scrollTo(entry);
        });
    }

    /**
     * Reloads the grade sheet once the edited cell has finished its edit, so the table is never changed in the middle of an edit.
     */
    private void reloadStudentsAfterEdit(String studentId) {
        Platform.runLater(() -> {
            reloadStudents();
            selectStudent(studentId);
        });
    }

    @FXML
    private void addStudent() {
        long courseId = getSelectedCourseId();
        Optional<Student> student =
            getOrShowError(() -> courseService.enrollStudent(getAccount(), courseId, studentIdField.getText(), studentNameField.getText()));
        if (!student.isPresent()) {
            return;
        }

        reloadCourses(courseId);
        selectStudent(student.get().getStudentId());
        studentIdField.clear();
        studentNameField.clear();
        studentIdField.requestFocus();
        showStatus(ADDED_STATUS_FORMAT, student.get().getDisplayName());
    }

    @FXML
    private void removeStudent() {
        GradeSheetEntry entry = studentTable.getSelectionModel().getSelectedItem();
        Optional<Course> course = getSelectedCourse();
        if (entry == null || !course.isPresent()) {
            return;
        }

        String studentName = entry.getStudent().getDisplayName();
        boolean confirmed = Alerts.confirm(
            getWindow(), String.format(REMOVE_STUDENT_HEADER_FORMAT, studentName),
            String.format(REMOVE_STUDENT_MESSAGE_FORMAT, course.get().getDisplayName()), REMOVE_ACTION
        );
        if (confirmed && runOrShowError(() -> courseService.removeStudent(getAccount(), course.get().getId(), entry.getStudentId()))) {
            reloadCourses(course.get().getId());
            showStatus(REMOVED_STATUS_FORMAT, studentName);
        }
    }

    private void commitName(CellEditEvent<GradeSheetEntry, String> event) {
        String studentId = event.getRowValue().getStudentId();
        runOrShowError(() -> courseService.renameStudent(getAccount(), getSelectedCourseId(), studentId, event.getNewValue()));
        reloadStudentsAfterEdit(studentId);
    }

    private void commitMark(CellEditEvent<GradeSheetEntry, String> event, MarkItem item) {
        String studentId = event.getRowValue().getStudentId();
        runOrShowError(() -> courseService.updateMark(getAccount(), getSelectedCourseId(), studentId, item, event.getNewValue()));
        reloadStudentsAfterEdit(studentId);
    }

    private void commitSpecialGrade(CellEditEvent<GradeSheetEntry, String> event) {
        String studentId = event.getRowValue().getStudentId();
        LetterGrade grade = LetterGrade.fromSymbol(event.getNewValue()).orElse(null);
        runOrShowError(() -> courseService.setSpecialGrade(getAccount(), getSelectedCourseId(), studentId, grade));
        reloadStudentsAfterEdit(studentId);
    }

    @FXML
    private void exportGradeSheet() {
        Optional<Course> course = getSelectedCourse();
        if (!course.isPresent()) {
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(EXPORT_DIALOG_TITLE);
        fileChooser.getExtensionFilters().add(new ExtensionFilter(StorageConfig.EXPORT_FILE_DESCRIPTION, StorageConfig.EXPORT_FILE_PATTERN));
        fileChooser.setInitialFileName(GradeSheetCsvExporter.getDefaultFileName(course.get()));
        findExportsDirectory().ifPresent(fileChooser::setInitialDirectory);
        File file = fileChooser.showSaveDialog(getWindow());
        if (file == null) {
            return;
        }

        try {
            GradeSheetCsvExporter.export(course.get(), resultService.getGradeSheet(course.get()), file.toPath());
            showStatus(EXPORTED_STATUS_FORMAT, file);
        } catch (IOException e) {
            Alerts.showError(getWindow(), String.format(EXPORT_FAILED_MESSAGE_FORMAT, file, e.getMessage()));
        }
    }

    private static Optional<File> findExportsDirectory() {
        try {
            return Optional.of(Files.createDirectories(StorageConfig.EXPORTS_DIRECTORY).toAbsolutePath().toFile());
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    @FXML
    private void showCourseStatistics() {
        getSelectedCourse().ifPresent(navigator::openCourseStatistics);
    }

    @FXML
    private void showStudentResults() {
        navigator.openStudentResults(
            Optional.ofNullable(studentTable.getSelectionModel().getSelectedItem()).map(GradeSheetEntry::getStudentId).orElse("")
        );
    }

    private static final class CourseRow {

        private final Course course;
        private final int studentCount;

        CourseRow(Course course, int studentCount) {
            this.course = course;
            this.studentCount = studentCount;
        }

        Course getCourse() {
            return course;
        }

        int getStudentCount() {
            return studentCount;
        }
    }
}
