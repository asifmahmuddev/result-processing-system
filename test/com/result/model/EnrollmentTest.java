package com.result.model;

import com.result.support.TestData;
import org.junit.Test;

import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EnrollmentTest {

    @Test
    public void aNewEnrollmentHasNoMarksAndNoSpecialGrade() {
        Enrollment enrollment = Enrollment.of(1, "100001");

        assertTrue(enrollment.getMarks().getMarkedItems().isEmpty());
        assertEquals(Optional.empty(), enrollment.getSpecialGrade());
    }

    @Test
    public void changingTheMarksKeepsTheSpecialGrade() {
        Enrollment enrollment = Enrollment.of(1, "100001").withSpecialGrade(LetterGrade.I).withMarks(TestData.totalOf("70"));

        assertEquals(Optional.of(LetterGrade.I), enrollment.getSpecialGrade());
        assertEquals(TestData.totalOf("70").getMark(TestData.FINAL), enrollment.getMarks().getMark(TestData.FINAL));
    }

    @Test(expected = IllegalArgumentException.class)
    public void onlyTeacherAssignableGradesCanBeGiven() {
        new Enrollment(1, "100001", Marks.NONE, LetterGrade.A);
    }
}
