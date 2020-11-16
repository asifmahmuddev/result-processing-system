package com.result.report;

import com.result.model.Course;
import com.result.model.Enrollment;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.Marks;
import com.result.model.Student;
import com.result.model.Term;
import com.result.support.TestData;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;

public class CourseStatisticsTest {

    private static final Course COURSE = TestData.course(1, "MAT101", Term.SPRING, 2020, "3");

    private static GradeSheetEntry entry(String studentId, Marks marks, LetterGrade grade) {
        return new GradeSheetEntry(new Student(studentId, "Student " + studentId), COURSE, new Enrollment(1, studentId, marks, null), grade, null);
    }

    @Test
    public void statisticsSummarizeTheGradeSheet() {
        List<GradeSheetEntry> entries = Arrays.asList(
            entry("1", TestData.totalOf("95"), LetterGrade.A),
            entry("2", TestData.totalOf("91"), LetterGrade.A),
            entry("3", TestData.totalOf("72"), LetterGrade.C),
            entry("4", TestData.totalOf("40"), LetterGrade.F),
            entry("5", Marks.NONE, LetterGrade.W),
            entry("6", Marks.NONE, null)
        );

        CourseStatistics statistics = CourseStatistics.of(entries);

        assertEquals(6, statistics.getStudentCount());
        assertEquals(1, statistics.getPendingCount());
        assertEquals(3, statistics.getPassedCount());
        assertEquals(1, statistics.getFailedCount());
        assertEquals(1, statistics.getOtherCount());
        assertEquals(Optional.of(new BigDecimal("74.50")), statistics.getAverageTotal());
        assertEquals(0, new BigDecimal("95").compareTo(statistics.getHighestTotal().get()));
        assertEquals(0, new BigDecimal("40").compareTo(statistics.getLowestTotal().get()));
        assertEquals(2, statistics.countOf(LetterGrade.A));
        assertEquals(0, statistics.countOf(LetterGrade.B));
    }

    @Test
    public void anEmptyCourseHasNoTotalsAndNoGrades() {
        CourseStatistics statistics = CourseStatistics.of(Collections.<GradeSheetEntry>emptyList());

        assertEquals(0, statistics.getStudentCount());
        assertEquals(Optional.empty(), statistics.getAverageTotal());
        assertEquals(Optional.empty(), statistics.getHighestTotal());
        for (LetterGrade grade : LetterGrade.values()) {
            assertEquals(0, statistics.countOf(grade));
        }
    }
}
