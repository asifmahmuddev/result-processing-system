package com.result.ui;

import com.result.model.CourseResult;
import com.result.model.Semester;
import com.result.model.Student;
import com.result.model.Transcript;
import com.result.service.ApplicationServices;
import com.result.service.InputValidator;
import com.result.util.DisplayFormats;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

public final class StudentResultsController extends FxmlController {

    private static final String STUDENT_ENTRY_FORMAT = "%s - %s";
    private static final String MATCH_COUNT_FORMAT = "%d student(s)";

    @FXML
    private VBox root;
    @FXML
    private TextField searchField;
    @FXML
    private ListView<Student> studentList;
    @FXML
    private Label matchCountLabel;
    @FXML
    private Label studentLabel;
    @FXML
    private Label cgpaLabel;
    @FXML
    private Label cgpaCreditsLabel;
    @FXML
    private Label earnedCreditsLabel;
    @FXML
    private TableView<CourseResult> resultTable;
    @FXML
    private TableColumn<CourseResult, Semester> semesterColumn;
    @FXML
    private TableColumn<CourseResult, String> codeColumn;
    @FXML
    private TableColumn<CourseResult, String> titleColumn;
    @FXML
    private TableColumn<CourseResult, String> creditColumn;
    @FXML
    private TableColumn<CourseResult, String> totalColumn;
    @FXML
    private TableColumn<CourseResult, String> gradeColumn;
    @FXML
    private TableColumn<CourseResult, String> gradePointColumn;

    public StudentResultsController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void initialize() {
        semesterColumn.setCellValueFactory(TableColumns.objectValue(result -> result.getCourse().getSemester()));
        codeColumn.setCellValueFactory(TableColumns.textValue(result -> result.getCourse().getCode()));
        titleColumn.setCellValueFactory(TableColumns.textValue(result -> result.getCourse().getTitle()));
        creditColumn.setCellValueFactory(TableColumns.textValue(result -> DisplayFormats.formatCredit(result.getCourse().getCredit())));
        creditColumn.setComparator(TableColumns.NUMERIC_ORDER);
        totalColumn.setCellValueFactory(TableColumns.textValue(result -> DisplayFormats.formatNumber(result.getTotal())));
        totalColumn.setComparator(TableColumns.NUMERIC_ORDER);
        gradeColumn.setCellValueFactory(TableColumns.textValue(result -> DisplayFormats.formatGrade(result.getGrade())));
        gradeColumn.setComparator(TableColumns.GRADE_ORDER);
        gradePointColumn.setCellValueFactory(TableColumns.textValue(result -> DisplayFormats.formatGradePoint(result.getGrade())));
        gradePointColumn.setComparator(TableColumns.NUMERIC_ORDER);

        studentList.setCellFactory(list -> new ListCell<Student>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                setText(empty || student == null ? null : String.format(STUDENT_ENTRY_FORMAT, student.getStudentId(), student.getName()));
            }
        });
        studentList.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> showResults(selected));
        searchField.textProperty().addListener((observable, previous, text) -> showMatches(text));
    }

    /**
     * Lists every student and, when a student ID is given, shows that student's results.
     */
    void search(String studentId) {
        showMatches("");
        String trimmedStudentId = InputValidator.trim(studentId);
        studentList.getItems().stream()
            .filter(student -> student.getStudentId().equalsIgnoreCase(trimmedStudentId))
            .findFirst()
            .ifPresent(this::selectStudent);
        searchField.requestFocus();
    }

    /**
     * Lists the students that match the search text, keeping the chosen student when it still matches.
     */
    private void showMatches(String searchText) {
        Student chosen = studentList.getSelectionModel().getSelectedItem();
        List<Student> matches = resultService.findStudents(searchText);
        studentList.getItems().setAll(matches);
        matchCountLabel.setText(String.format(MATCH_COUNT_FORMAT, matches.size()));
        if (chosen != null) {
            matches.stream().filter(student -> student.getStudentId().equals(chosen.getStudentId())).findFirst().ifPresent(this::selectStudent);
        }
    }

    private void selectStudent(Student student) {
        studentList.getSelectionModel().select(student);
        studentList.scrollTo(student);
    }

    /**
     * Chooses the first student in the list, so that typing an ID or name and pressing Enter shows that student.
     */
    @FXML
    private void selectFirstMatch() {
        if (!studentList.getItems().isEmpty()) {
            selectStudent(studentList.getItems().get(0));
        }
    }

    private void showResults(Student student) {
        Optional<Transcript> transcript = student == null ? Optional.empty() : resultService.findTranscript(student.getStudentId());
        if (!transcript.isPresent()) {
            studentLabel.setText("");
            cgpaLabel.setText("");
            cgpaCreditsLabel.setText("");
            earnedCreditsLabel.setText("");
            resultTable.getItems().clear();
            return;
        }

        studentLabel.setText(transcript.get().getStudent().getDisplayName());
        cgpaLabel.setText(DisplayFormats.formatCgpa(transcript.get().getSummary().getCgpa()));
        cgpaCreditsLabel.setText(DisplayFormats.formatCredit(transcript.get().getSummary().getCgpaCredits()));
        earnedCreditsLabel.setText(DisplayFormats.formatCredit(transcript.get().getSummary().getEarnedCredits()));
        resultTable.getItems().setAll(transcript.get().getResults());
    }
}
