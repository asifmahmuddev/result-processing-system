package com.result.model;

import com.result.support.TestData;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

import static com.result.support.TestData.withMark;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MarkSchemeTest {

    private static final MarkItem MID_TERM_1 = MarkItem.of(MarkComponent.MID_TERM_1);
    private static final MarkItem MID_TERM_2 = MarkItem.of(MarkComponent.MID_TERM_2);
    private static final MarkItem FINAL = MarkItem.of(MarkComponent.FINAL);
    private static final MarkItem LAB = MarkItem.of(MarkComponent.LAB);
    private static final MarkItem EXTRA = MarkItem.of(MarkComponent.EXTRA);

    // Three quizzes out of 10 with the best two counted, two mid terms out of 20, and a final out of 50.
    private static final MarkScheme STANDARD = MarkScheme.standard(TestData.THEORY_ONLY);

    private static Marks quizzes(String... quizMarks) {
        Marks marks = Marks.NONE;
        for (int index = 0; index < quizMarks.length; index++) {
            marks = withMark(marks, MarkItem.quiz(index + 1), quizMarks[index]);
        }

        return marks;
    }

    private static Marks parts(Marks marks, String midTerm1, String midTerm2, String finalExam) {
        return marks
            .withMark(MID_TERM_1, new BigDecimal(midTerm1))
            .withMark(MID_TERM_2, new BigDecimal(midTerm2))
            .withMark(FINAL, new BigDecimal(finalExam));
    }

    @Test
    public void theStandardSchemesAddUpToOneHundred() {
        MarkScheme labScheme = MarkScheme.standard(TestData.THEORY_AND_LAB);
        MarkScheme labOnlyScheme = MarkScheme.standard(TestData.LAB_ONLY);

        assertEquals(10, STANDARD.getMaximum(MarkComponent.QUIZ));
        assertEquals(20, STANDARD.getMaximum(MarkComponent.MID_TERM_1));
        assertEquals(20, STANDARD.getMaximum(MarkComponent.MID_TERM_2));
        assertEquals(50, STANDARD.getMaximum(MarkComponent.FINAL));
        assertEquals(0, STANDARD.getMaximum(MarkComponent.LAB));
        assertEquals(20, labScheme.getMaximum(MarkComponent.LAB));
        assertEquals(40, labScheme.getMaximum(MarkComponent.FINAL));
        assertEquals(3, labScheme.getQuizCount());
        assertEquals(2, labScheme.getCountedQuizCount());
        assertEquals(Arrays.asList(LAB), labOnlyScheme.getItems());
        assertEquals(100, labOnlyScheme.getMaximum(MarkComponent.LAB));
    }

    @Test
    public void itemsAreTheQuizzesThenEveryUsedPart() {
        MarkScheme scheme = new MarkScheme(2, 1, 10, 30, 0, 40, 20, 5);

        assertEquals(Arrays.asList(MarkItem.quiz(1), MarkItem.quiz(2), MID_TERM_1, FINAL, LAB, EXTRA), scheme.getItems());
        assertTrue(scheme.includes(MarkItem.quiz(2)));
        assertFalse(scheme.includes(MarkItem.quiz(3)));
        assertFalse(scheme.includes(MID_TERM_2));
        assertEquals(new BigDecimal("10"), scheme.getMaximum(MarkItem.quiz(1)));
    }

    @Test
    public void theQuizMarkAveragesTheBestCountedQuizzes() {
        assertEquals(Optional.of(new BigDecimal("8.50")), STANDARD.getQuizMark(quizzes("6", "9", "8")));
        assertEquals(Optional.of(new BigDecimal("9.00")), new MarkScheme(3, 1, 10, 20, 20, 50, 0, 0).getQuizMark(quizzes("6", "9", "8")));
    }

    @Test
    public void countingEveryQuizAveragesThemAllRoundedToTwoDecimals() {
        MarkScheme everyQuiz = new MarkScheme(3, 3, 10, 20, 20, 50, 0, 0);

        assertEquals(Optional.of(new BigDecimal("8.67")), everyQuiz.getQuizMark(quizzes("8", "9", "9")));
    }

    @Test
    public void theQuizMarkWaitsForEveryQuiz() {
        assertEquals(Optional.empty(), STANDARD.getQuizMark(quizzes("6", "9")));
        assertEquals(Optional.empty(), new MarkScheme(0, 0, 0, 30, 30, 40, 0, 0).getQuizMark(Marks.NONE));
    }

    @Test
    public void theTotalAddsTheQuizMarkAndTheOtherParts() {
        Marks marks = parts(quizzes("6", "9", "8"), "15", "17.5", "41");

        assertTrue(STANDARD.isComplete(marks));
        assertEquals(Optional.of(new BigDecimal("82.00")), STANDARD.getTotal(marks));
    }

    @Test
    public void marksAreCompleteWithoutExtraButNotWithoutAQuiz() {
        MarkScheme withExtra = new MarkScheme(1, 1, 10, 20, 20, 50, 0, 5);
        Marks withoutExtra = parts(quizzes("7"), "10", "10", "30");
        Marks withoutQuiz = parts(Marks.NONE, "10", "10", "30");

        assertTrue(withExtra.isComplete(withoutExtra));
        assertEquals(Optional.of(new BigDecimal("57.00")), withExtra.getTotal(withoutExtra));
        assertFalse(withExtra.isComplete(withoutQuiz));
        assertEquals(Optional.empty(), withExtra.getTotal(withoutQuiz));
    }

    @Test
    public void extraMarksAreABonusButTheTotalStopsAtOneHundred() {
        MarkScheme withExtra = new MarkScheme(0, 0, 0, 20, 20, 60, 0, 10);
        Marks nearlyFull = withMark(parts(Marks.NONE, "19", "20", "58"), EXTRA, "5");
        Marks modest = withMark(parts(Marks.NONE, "10", "10", "40"), EXTRA, "5");

        assertEquals(Optional.of(new BigDecimal("100")), withExtra.getTotal(nearlyFull));
        assertEquals(0, new BigDecimal("65").compareTo(withExtra.getTotal(modest).get()));
    }

    @Test
    public void aLabOnlyCourseIsMarkedByItsLab() {
        MarkScheme labOnlyScheme = MarkScheme.standard(TestData.LAB_ONLY);

        assertFalse(labOnlyScheme.isComplete(Marks.NONE));
        assertEquals(Optional.of(new BigDecimal("72.5")), labOnlyScheme.getTotal(withMark(Marks.NONE, LAB, "72.5")));
    }

    @Test
    public void aLabCourseNeedsTheLabMark() {
        MarkScheme labScheme = MarkScheme.standard(TestData.THEORY_AND_LAB);
        Marks withoutLab = parts(quizzes("10", "10", "10"), "15", "15", "40");

        assertFalse(labScheme.isComplete(withoutLab));
        assertEquals(Optional.of(new BigDecimal("100.00")), labScheme.getTotal(withMark(withoutLab, LAB, "20")));
    }

    @Test
    public void quizzesCanCountWithALabAlone() {
        MarkScheme labWithQuizzes = new MarkScheme(4, 4, 20, 0, 0, 0, 80, 0);

        assertEquals(Arrays.asList(MarkItem.quiz(1), MarkItem.quiz(2), MarkItem.quiz(3), MarkItem.quiz(4), LAB), labWithQuizzes.getItems());
        assertEquals(Optional.of(new BigDecimal("92.00")), labWithQuizzes.getTotal(withMark(quizzes("20", "18", "16", "10"), LAB, "76")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void theMaximumsMustAddUpToOneHundred() {
        new MarkScheme(3, 2, 10, 20, 20, 40, 0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void atMostEveryQuizCanBeCounted() {
        new MarkScheme(2, 3, 10, 20, 20, 50, 0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void aCourseWithoutQuizzesCountsNone() {
        new MarkScheme(0, 1, 0, 20, 20, 60, 0, 0);
    }
}
