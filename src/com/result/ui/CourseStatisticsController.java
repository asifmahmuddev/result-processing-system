package com.result.ui;

import com.result.config.DisplayConfig;
import com.result.model.Course;
import com.result.model.LetterGrade;
import com.result.report.CourseStatistics;
import com.result.service.ApplicationServices;
import com.result.util.DisplayFormats;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class CourseStatisticsController extends FxmlController {

    private static final String COURSE_TITLE_FORMAT = "%s - %s";
    // Space above the tallest bar, in students, so that it never touches the top of the chart.
    private static final int CHART_HEADROOM = 1;

    @FXML
    private VBox root;
    @FXML
    private Label courseLabel;
    @FXML
    private Label studentsLabel;
    @FXML
    private Label pendingLabel;
    @FXML
    private Label averageLabel;
    @FXML
    private Label highestLabel;
    @FXML
    private Label lowestLabel;
    @FXML
    private Label passedLabel;
    @FXML
    private Label failedLabel;
    @FXML
    private Label otherLabel;
    @FXML
    private BarChart<String, Number> gradeChart;
    @FXML
    private CategoryAxis gradeAxis;
    @FXML
    private NumberAxis studentCountAxis;

    public CourseStatisticsController(ApplicationServices services, Navigator navigator) {
        super(services, navigator);
    }

    @Override
    protected Node getRoot() {
        return root;
    }

    void show(Course course) {
        CourseStatistics statistics = CourseStatistics.of(resultService.getGradeSheet(course));
        courseLabel.setText(String.format(COURSE_TITLE_FORMAT, course.getDisplayName(), course.getTitle()));
        studentsLabel.setText(String.valueOf(statistics.getStudentCount()));
        pendingLabel.setText(String.valueOf(statistics.getPendingCount()));
        averageLabel.setText(formatTotal(statistics.getAverageTotal()));
        highestLabel.setText(formatTotal(statistics.getHighestTotal()));
        lowestLabel.setText(formatTotal(statistics.getLowestTotal()));
        passedLabel.setText(String.valueOf(statistics.getPassedCount()));
        failedLabel.setText(String.valueOf(statistics.getFailedCount()));
        otherLabel.setText(String.valueOf(statistics.getOtherCount()));
        drawGradeChart(statistics);
    }

    private static String formatTotal(Optional<BigDecimal> total) {
        return total.map(DisplayFormats::formatNumber).orElse(DisplayConfig.NOT_APPLICABLE);
    }

    private void drawGradeChart(CourseStatistics statistics) {
        List<LetterGrade> chartedGrades = Arrays.stream(LetterGrade.values())
            .filter(grade -> grade.isScoreBased() || statistics.countOf(grade) > 0)
            .collect(Collectors.toList());
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        chartedGrades.forEach(grade -> series.getData().add(new XYChart.Data<>(grade.getSymbol(), statistics.countOf(grade))));
        gradeAxis.setCategories(FXCollections.observableArrayList(chartedGrades.stream().map(LetterGrade::getSymbol).collect(Collectors.toList())));
        studentCountAxis.setUpperBound(chartedGrades.stream().mapToLong(statistics::countOf).max().orElse(0) + CHART_HEADROOM);
        gradeChart.getData().setAll(Collections.singletonList(series));
    }
}
