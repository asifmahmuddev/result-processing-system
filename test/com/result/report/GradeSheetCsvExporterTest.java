package com.result.report;

import com.result.model.Course;
import com.result.model.Enrollment;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Marks;
import com.result.model.Student;
import com.result.model.Term;
import com.result.support.TestData;
import org.junit.Test;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class GradeSheetCsvExporterTest {

    // Two quizzes out of 10 with the best one counted, Mid Term I out of 20, Final out of 50, Lab out of 20, and up to 5 extra marks.
    private static final Course COURSE = TestData.course(1, "CSE207", Term.SPRING, 2020, TestData.THEORY_AND_LAB, new MarkScheme(2, 1, 10, 20, 0, 50, 20, 5));

    @Test
    public void theColumnsFollowTheMarkScheme() {
        assertEquals(
            Arrays.asList("No", "Student ID", "Name", "Quiz I", "Quiz II", "Quiz Mark", "Mid Term I", "Final", "Lab", "Extra", "Total", "Grade", "Grade Point"),
            GradeSheetCsvExporter.getHeaders(COURSE)
        );
        assertEquals(
            Arrays.asList("No", "Student ID", "Name", "Final", "Total", "Grade", "Grade Point"),
            GradeSheetCsvExporter.getHeaders(TestData.course(2, "ENG101", Term.SPRING, 2020, "3"))
        );
    }

    @Test
    public void theGradeSheetIsWrittenAsCsv() throws Exception {
        Marks marks = Marks.NONE
            .withMark(MarkItem.quiz(1), new BigDecimal("8"))
            .withMark(MarkItem.quiz(2), new BigDecimal("6.5"))
            .withMark(MarkItem.of(MarkComponent.MID_TERM_1), new BigDecimal("17.5"))
            .withMark(TestData.FINAL, new BigDecimal("41"))
            .withMark(MarkItem.of(MarkComponent.LAB), new BigDecimal("18"))
            .withMark(MarkItem.of(MarkComponent.EXTRA), new BigDecimal("2"));
        GradeSheetEntry gradedEntry = new GradeSheetEntry(
            new Student("100001", "Hart, Tom"), COURSE, new Enrollment(1, "100001", marks, null), LetterGrade.B_PLUS, new BigDecimal("3.30")
        );
        GradeSheetEntry withdrawnEntry = new GradeSheetEntry(
            new Student("100002", "Amy \"Ames\" Webb"), COURSE, new Enrollment(1, "100002", Marks.NONE, LetterGrade.W), LetterGrade.W, null
        );
        StringWriter writer = new StringWriter();

        GradeSheetCsvExporter.write(COURSE, Arrays.asList(gradedEntry, withdrawnEntry), writer);

        assertEquals("No,Student ID,Name,Quiz I,Quiz II,Quiz Mark,Mid Term I,Final,Lab,Extra,Total,Grade,Grade Point\n"
            + "1,100001,\"Hart, Tom\",8,6.5,8,17.5,41,18,2,86.5,B+,3.30\n"
            + "2,100002,\"Amy \"\"Ames\"\" Webb\",,,,,,,,,W,\n", writer.toString());
    }

    @Test
    public void theFileIsNamedAfterTheCourse() {
        assertEquals("CSE207_section-1_Spring-2020.csv", GradeSheetCsvExporter.getDefaultFileName(COURSE));
    }
}
