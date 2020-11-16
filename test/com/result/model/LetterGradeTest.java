package com.result.model;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LetterGradeTest {

    private static LetterGrade gradeFor(String total) {
        return LetterGrade.fromScore(new BigDecimal(total));
    }

    @Test
    public void scoresMapToTheGradingScaleAtEveryBoundary() {
        assertEquals(LetterGrade.A_PLUS, gradeFor("100"));
        assertEquals(LetterGrade.A_PLUS, gradeFor("97"));
        assertEquals(LetterGrade.A, gradeFor("96.99"));
        assertEquals(LetterGrade.A, gradeFor("90"));
        assertEquals(LetterGrade.A_MINUS, gradeFor("89.99"));
        assertEquals(LetterGrade.A_MINUS, gradeFor("87"));
        assertEquals(LetterGrade.B_PLUS, gradeFor("86.99"));
        assertEquals(LetterGrade.B_PLUS, gradeFor("83"));
        assertEquals(LetterGrade.B, gradeFor("82.99"));
        assertEquals(LetterGrade.B, gradeFor("80"));
        assertEquals(LetterGrade.B_MINUS, gradeFor("79.99"));
        assertEquals(LetterGrade.B_MINUS, gradeFor("77"));
        assertEquals(LetterGrade.C_PLUS, gradeFor("76.99"));
        assertEquals(LetterGrade.C_PLUS, gradeFor("73"));
        assertEquals(LetterGrade.C, gradeFor("72.99"));
        assertEquals(LetterGrade.C, gradeFor("70"));
        assertEquals(LetterGrade.C_MINUS, gradeFor("69.99"));
        assertEquals(LetterGrade.C_MINUS, gradeFor("67"));
        assertEquals(LetterGrade.D_PLUS, gradeFor("66.99"));
        assertEquals(LetterGrade.D_PLUS, gradeFor("63"));
        assertEquals(LetterGrade.D, gradeFor("62.99"));
        assertEquals(LetterGrade.D, gradeFor("60"));
        assertEquals(LetterGrade.F, gradeFor("59.99"));
        assertEquals(LetterGrade.F, gradeFor("0"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void totalsAboveOneHundredAreRejected() {
        gradeFor("100.01");
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeTotalsAreRejected() {
        gradeFor("-1");
    }

    @Test
    public void gradePointsFollowTheScale() {
        assertEquals(Optional.of(new BigDecimal("4.00")), LetterGrade.A_PLUS.getGradePoint());
        assertEquals(Optional.of(new BigDecimal("4.00")), LetterGrade.A.getGradePoint());
        assertEquals(Optional.of(new BigDecimal("3.70")), LetterGrade.A_MINUS.getGradePoint());
        assertEquals(Optional.of(new BigDecimal("1.00")), LetterGrade.D.getGradePoint());
        assertEquals(Optional.of(new BigDecimal("0.00")), LetterGrade.F.getGradePoint());
        assertEquals(Optional.of(new BigDecimal("0.00")), LetterGrade.U.getGradePoint());
    }

    @Test
    public void failAndUnsatisfactoryCountInCgpaWithoutEarningCredit() {
        for (LetterGrade grade : Arrays.asList(LetterGrade.F, LetterGrade.U)) {
            assertTrue(grade.isCountedInCgpa());
            assertFalse(grade.earnsCredit());
            assertTrue(grade.isFailing());
        }
    }

    @Test
    public void incompleteRetakenAndWithdrawnNeitherCountNorEarnCredit() {
        for (LetterGrade grade : Arrays.asList(LetterGrade.I, LetterGrade.R, LetterGrade.W)) {
            assertFalse(grade.isCountedInCgpa());
            assertFalse(grade.earnsCredit());
            assertEquals(Optional.empty(), grade.getGradePoint());
        }
    }

    @Test
    public void passAndSatisfactoryEarnCreditWithoutCounting() {
        for (LetterGrade grade : Arrays.asList(LetterGrade.P, LetterGrade.S)) {
            assertFalse(grade.isCountedInCgpa());
            assertTrue(grade.earnsCredit());
        }
    }

    @Test
    public void onlyIncompleteWithdrawnSatisfactoryUnsatisfactoryAndPassCanBeGivenByTeachers() {
        assertEquals(
            Arrays.asList(LetterGrade.I, LetterGrade.W, LetterGrade.S, LetterGrade.U, LetterGrade.P), LetterGrade.getTeacherAssignableGrades()
        );
        assertFalse(LetterGrade.R.isTeacherAssignable());
        assertFalse(LetterGrade.A.isTeacherAssignable());
        assertFalse(LetterGrade.F.isTeacherAssignable());
    }

    @Test
    public void symbolsLookUpGrades() {
        assertEquals(Optional.of(LetterGrade.B_MINUS), LetterGrade.fromSymbol("B-"));
        assertEquals(Optional.of(LetterGrade.A_PLUS), LetterGrade.fromSymbol("A+"));
        assertEquals(Optional.empty(), LetterGrade.fromSymbol("E"));
    }

    @Test
    public void descriptionsMatchThePolicy() {
        assertEquals("Excellent", LetterGrade.A_PLUS.getDescription());
        assertEquals("Very Good", LetterGrade.A_MINUS.getDescription());
        assertEquals("Passing", LetterGrade.D_PLUS.getDescription());
        assertEquals("Retaken", LetterGrade.R.getDescription());
        assertEquals("Pass", LetterGrade.P.getDescription());
    }
}
