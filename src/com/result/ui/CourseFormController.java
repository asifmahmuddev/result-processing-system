package com.result.ui;

import com.result.config.AcademicConfig;
import com.result.config.ValidationRule;
import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.CourseCredits;
import com.result.model.MarkComponent;
import com.result.model.MarkScheme;
import com.result.model.Term;
import com.result.service.ApplicationServices;
import com.result.service.InputValidator;
import com.result.service.MarkSchemeInput;
import com.result.util.DisplayFormats;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class CourseFormController extends FxmlController {

    private static final String ADD_TITLE = "Add a Course";
    private static final String EDIT_TITLE_FORMAT = "Edit %s";
    private static final String ADD_LABEL = "Add Course";
    private static final String SAVE_LABEL = "Save Changes";
    private static final String NO_THEORY_NOTE = "This course has no theory.";
    private static final String NO_LAB_NOTE = "This course has no lab.";
    private static final String MAXIMUM_TOTAL_FORMAT = "The quiz mark, mid terms, final, and lab are out of %s together; they must add up to %s.";
    private static final String ERROR_STYLE = "error-text";

    @FXML
    private VBox root;
    @FXML
    private Label titleLabel;
    @FXML
    private ComboBox<CatalogCourse> catalogChoice;
    @FXML
    private Label creditLabel;
    @FXML
    private TextField sectionField;
    @FXML
    private ComboBox<Term> termChoice;
    @FXML
    private TextField yearField;
    @FXML
    private TextField quizCountField;
    @FXML
    private TextField countedQuizCountField;
    @FXML
    private TextField quizMaximumField;
    @FXML
    private TextField midTerm1MaximumField;
    @FXML
    private TextField midTerm2MaximumField;
    @FXML
    private TextField finalMaximumField;
    @FXML
    private TextField labMaximumField;
    @FXML
    private Label labNoteLabel;
    @FXML
    private Label theoryNoteLabel;
    @FXML
    private TextField extraMaximumField;
    @FXML
    private Label maximumTotalLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button saveButton;

    private Account teacher;
    private Course course;
    private Consumer<Course> onSaved;
    private boolean schemeHasTheory;
    private boolean schemeHasLab;
    private boolean courseHasTheory;
    private boolean courseHasLab;

    public CourseFormController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    @FXML
    private void initialize() {
        termChoice.getItems().setAll(Term.values());
        List<TextField> partMaximumFields =
            Arrays.asList(quizCountField, quizMaximumField, midTerm1MaximumField, midTerm2MaximumField, finalMaximumField, labMaximumField);
        partMaximumFields.forEach(field -> field.textProperty().addListener((observable, previous, text) -> showMaximumTotal()));
        quizCountField.textProperty().addListener((observable, previous, text) -> enablePartFields());
        catalogChoice.valueProperty().addListener((observable, previous, selected) -> showCatalogCourse(selected));
    }

    void open(Account courseTeacher, Course courseToEdit, Consumer<Course> savedAction) {
        teacher = courseTeacher;
        course = courseToEdit;
        onSaved = savedAction;
        List<CatalogCourse> catalog = catalogService.getCourses();
        catalogChoice.getItems().setAll(catalog);
        if (course == null) {
            titleLabel.setText(ADD_TITLE);
            saveButton.setText(ADD_LABEL);
            LocalDate today = LocalDate.now();
            termChoice.setValue(Term.of(today.getMonth()));
            yearField.setText(String.valueOf(today.getYear()));
            showCatalogCourse(null);
            return;
        }

        titleLabel.setText(String.format(EDIT_TITLE_FORMAT, course.getDisplayName()));
        saveButton.setText(SAVE_LABEL);
        CatalogCourse ownCourse = course.toCatalogCourse();
        Optional<CatalogCourse> listed = catalog.stream().filter(entry -> entry.getCode().equalsIgnoreCase(course.getCode())).findFirst();
        if (listed.isPresent()) {
            catalogChoice.getItems().set(catalog.indexOf(listed.get()), ownCourse);
        } else {
            catalogChoice.getItems().add(0, ownCourse);
        }

        catalogChoice.setValue(ownCourse);
        sectionField.setText(String.valueOf(course.getSection()));
        termChoice.setValue(course.getSemester().getTerm());
        yearField.setText(String.valueOf(course.getSemester().getYear()));
        fillMarkScheme(course.getMarkScheme());
    }

    /**
     * Shows the chosen course's credits and opens the fields of its parts. When the scheme in the form is for another kind of course, the suggested scheme for
     * this course is filled in.
     */
    private void showCatalogCourse(CatalogCourse selected) {
        CourseCredits credits = selected == null ? null : selected.getCredits();
        creditLabel.setText(credits == null ? "" : DisplayFormats.formatCredits(credits));
        courseHasTheory = credits != null && credits.hasTheory();
        courseHasLab = credits != null && credits.hasLab();
        if (credits != null && (courseHasTheory != schemeHasTheory || courseHasLab != schemeHasLab)) {
            fillMarkScheme(MarkScheme.standard(credits));
        }

        theoryNoteLabel.setText(credits == null || courseHasTheory ? "" : NO_THEORY_NOTE);
        labNoteLabel.setText(credits == null || courseHasLab ? "" : NO_LAB_NOTE);
        enablePartFields();
        showMaximumTotal();
    }

    private void fillMarkScheme(MarkScheme scheme) {
        schemeHasTheory =
            scheme.getMaximum(MarkComponent.MID_TERM_1) + scheme.getMaximum(MarkComponent.MID_TERM_2) + scheme.getMaximum(MarkComponent.FINAL) > 0;
        schemeHasLab = scheme.getMaximum(MarkComponent.LAB) > 0;
        MarkSchemeInput input = MarkSchemeInput.of(scheme);
        quizCountField.setText(input.getQuizCount());
        countedQuizCountField.setText(input.getCountedQuizCount());
        quizMaximumField.setText(input.getQuizMaximum());
        midTerm1MaximumField.setText(input.getMidTerm1Maximum());
        midTerm2MaximumField.setText(input.getMidTerm2Maximum());
        finalMaximumField.setText(input.getFinalMaximum());
        labMaximumField.setText(input.getLabMaximum());
        extraMaximumField.setText(input.getExtraMaximum());
    }

    private void enablePartFields() {
        quizCountField.setDisable(catalogChoice.getValue() == null);
        Arrays.asList(midTerm1MaximumField, midTerm2MaximumField, finalMaximumField).forEach(field -> field.setDisable(!courseHasTheory));
        boolean noQuizzes = catalogChoice.getValue() == null || readNumber(quizCountField).map(count -> count.signum() == 0).orElse(false);
        countedQuizCountField.setDisable(noQuizzes);
        quizMaximumField.setDisable(noQuizzes);
        labMaximumField.setDisable(!courseHasLab);
    }

    /**
     * Shows the sum of the maximums the course uses, which the scheme needs to add up to the maximum total marks.
     */
    private void showMaximumTotal() {
        if (catalogChoice.getValue() == null) {
            maximumTotalLabel.setText("");
            return;
        }

        boolean hasQuizzes = readNumber(quizCountField).map(count -> count.signum() > 0).orElse(false);
        List<TextField> usedFields = new ArrayList<>();
        if (hasQuizzes) {
            usedFields.add(quizMaximumField);
        }

        if (courseHasTheory) {
            usedFields.addAll(Arrays.asList(midTerm1MaximumField, midTerm2MaximumField, finalMaximumField));
        }

        if (courseHasLab) {
            usedFields.add(labMaximumField);
        }

        BigDecimal total = usedFields.stream().map(field -> readNumber(field).orElse(BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        maximumTotalLabel.setText(
            String.format(MAXIMUM_TOTAL_FORMAT, DisplayFormats.formatNumber(total), DisplayFormats.formatNumber(AcademicConfig.MAXIMUM_TOTAL_MARKS))
        );
        maximumTotalLabel.getStyleClass().remove(ERROR_STYLE);
        if (total.compareTo(AcademicConfig.MAXIMUM_TOTAL_MARKS) != 0) {
            maximumTotalLabel.getStyleClass().add(ERROR_STYLE);
        }
    }

    /**
     * Reads a whole number from a field, or nothing when the field holds something else, so the running total ignores typing in progress.
     */
    private static Optional<BigDecimal> readNumber(TextField field) {
        String text = InputValidator.trim(field.getText());
        return ValidationRule.WHOLE_NUMBER.isSatisfiedBy(text) ? Optional.of(new BigDecimal(text)) : Optional.empty();
    }

    private MarkSchemeInput readMarkScheme() {
        return new MarkSchemeInput(
            quizCountField.getText(), countedQuizCountField.getText(), quizMaximumField.getText(), midTerm1MaximumField.getText(),
            midTerm2MaximumField.getText(), finalMaximumField.getText(), labMaximumField.getText(), extraMaximumField.getText()
        );
    }

    @FXML
    private void save() {
        Optional<Course> saved = getOrShowError(this::saveCourse, messageLabel);
        if (saved.isPresent()) {
            closeWindow();
            onSaved.accept(saved.get());
        }
    }

    private Course saveCourse() throws ValidationException {
        return course == null
            ? courseService.addCourse(teacher, catalogChoice.getValue(), sectionField.getText(), termChoice.getValue(), yearField.getText(), readMarkScheme())
            : courseService.updateCourse(
                teacher, course.getId(), catalogChoice.getValue(), sectionField.getText(), termChoice.getValue(), yearField.getText(), readMarkScheme()
            );
    }
}
