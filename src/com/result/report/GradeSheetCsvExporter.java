package com.result.report;

import com.result.config.StorageConfig;
import com.result.model.Course;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.MarkItem;
import com.result.util.CsvFormat;
import com.result.util.DisplayFormats;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class GradeSheetCsvExporter {

    private static final String QUIZ_MARK_HEADER = "Quiz Mark";
    private static final String BLANK = "";

    private GradeSheetCsvExporter() {}

    public static List<String> getHeaders(Course course) {
        List<String> headers = new ArrayList<>();
        headers.add("No");
        headers.add("Student ID");
        headers.add("Name");
        for (MarkItem item : course.getMarkScheme().getItems()) {
            headers.add(item.getLabel());
            if (isLastQuiz(course, item)) {
                headers.add(QUIZ_MARK_HEADER);
            }
        }

        headers.add("Total");
        headers.add("Grade");
        headers.add("Grade Point");
        return headers;
    }

    public static String getDefaultFileName(Course course) {
        return String.format(
            StorageConfig.EXPORT_FILE_NAME_FORMAT, course.getCode(), course.getSection(),
            course.getSemester().getTerm().getDisplayName(), course.getSemester().getYear()
        );
    }

    /**
     * Writes the grade sheet to the file, replacing the file if it exists.
     */
    public static void export(Course course, List<GradeSheetEntry> entries, Path file) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file, StorageConfig.EXPORT_CHARSET)) {
            write(course, entries, writer);
        }
    }

    public static void write(Course course, List<GradeSheetEntry> entries, Writer writer) throws IOException {
        writer.write(CsvFormat.formatLine(getHeaders(course)));
        int rowNumber = 1;
        for (GradeSheetEntry entry : entries) {
            writer.write(CsvFormat.formatLine(toRow(course, rowNumber++, entry)));
        }
    }

    private static List<String> toRow(Course course, int rowNumber, GradeSheetEntry entry) {
        List<String> row = new ArrayList<>();
        row.add(String.valueOf(rowNumber));
        row.add(entry.getStudentId());
        row.add(entry.getStudent().getName());
        for (MarkItem item : course.getMarkScheme().getItems()) {
            row.add(DisplayFormats.formatNumber(entry.getMarks().getMark(item)));
            if (isLastQuiz(course, item)) {
                row.add(DisplayFormats.formatNumber(entry.getQuizMark()));
            }
        }

        row.add(DisplayFormats.formatNumber(entry.getTotal()));
        row.add(DisplayFormats.formatGrade(entry.getGrade()));
        row.add(entry.getGrade().flatMap(LetterGrade::getGradePoint).map(DisplayFormats::formatGradePointValue).orElse(BLANK));
        return row;
    }

    private static boolean isLastQuiz(Course course, MarkItem item) {
        return item.isQuiz() && item.getQuizNumber() == course.getMarkScheme().getQuizCount();
    }
}
