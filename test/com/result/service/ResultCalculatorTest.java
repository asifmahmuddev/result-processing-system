package com.result.service;

import com.result.model.CgpaSummary;
import com.result.model.Course;
import com.result.model.CourseAttempt;
import com.result.model.CourseResult;
import com.result.model.Enrollment;
import com.result.model.LetterGrade;
import com.result.model.Marks;
import com.result.model.Term;
import com.result.support.TestData;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;

public class ResultCalculatorTest {

    private final List<CourseAttempt> attempts = new ArrayList<>();

    private Course take(long courseId, String code, Term term, int year, String credit, Marks marks, LetterGrade specialGrade) {
        Course course = TestData.course(courseId, code, term, year, credit);
        attempts.add(new CourseAttempt(course, new Enrollment(courseId, "S1", marks, specialGrade)));
        return course;
    }

    private Course takeWithTotal(long courseId, String code, Term term, int year, String credit, String total) {
        return take(courseId, code, term, year, credit, TestData.totalOf(total), null);
    }

    private Course takeWithSpecialGrade(long courseId, String code, Term term, int year, String credit, LetterGrade grade) {
        return take(courseId, code, term, year, credit, Marks.NONE, grade);
    }

    private Course takeWithoutResult(long courseId, String code, Term term, int year, String credit) {
        return take(courseId, code, term, year, credit, Marks.NONE, null);
    }

    private List<CourseResult> resolveResults() {
        return ResultCalculator.resolveResults(attempts);
    }

    private CgpaSummary summarize() {
        return ResultCalculator.summarize(resolveResults());
    }

    private static Optional<BigDecimal> cgpa(String value) {
        return Optional.of(new BigDecimal(value));
    }

    @Test
    public void cgpaIsGradePointsOverCreditsUsedInCgpa() {
        takeWithTotal(1, "CSE101", Term.SPRING, 2020, "3.0", "92");
        takeWithTotal(2, "MAT101", Term.SPRING, 2020, "3.0", "85");
        takeWithTotal(3, "PHY101", Term.SPRING, 2020, "1.0", "50");
        takeWithSpecialGrade(4, "ENG101", Term.SPRING, 2020, "3.0", LetterGrade.W);

        CgpaSummary summary = summarize();

        assertEquals(0, new BigDecimal("21.9").compareTo(summary.getGradePoints()));
        assertEquals(0, new BigDecimal("7").compareTo(summary.getCgpaCredits()));
        assertEquals(cgpa("3.13"), summary.getCgpa());
        assertEquals(0, new BigDecimal("6").compareTo(summary.getEarnedCredits()));
    }

    @Test
    public void unsatisfactoryCountsLikeAFail() {
        takeWithTotal(1, "CSE101", Term.SPRING, 2020, "3.0", "95");
        takeWithSpecialGrade(2, "LAB101", Term.SPRING, 2020, "3.0", LetterGrade.U);

        assertEquals(cgpa("2.00"), summarize().getCgpa());
        assertEquals(0, new BigDecimal("3").compareTo(summarize().getEarnedCredits()));
    }

    @Test
    public void passAndSatisfactoryEarnCreditButStayOutOfCgpa() {
        takeWithTotal(1, "CSE101", Term.SPRING, 2020, "3.0", "95");
        takeWithSpecialGrade(2, "ENG100", Term.SPRING, 2020, "1.0", LetterGrade.P);
        takeWithSpecialGrade(3, "LAB100", Term.SPRING, 2020, "1.0", LetterGrade.S);

        CgpaSummary summary = summarize();

        assertEquals(cgpa("4.00"), summary.getCgpa());
        assertEquals(0, new BigDecimal("3").compareTo(summary.getCgpaCredits()));
        assertEquals(0, new BigDecimal("5").compareTo(summary.getEarnedCredits()));
    }

    @Test
    public void aRetakenCourseTurnsTheEarlierAttemptIntoRetaken() {
        takeWithTotal(1, "CSE101", Term.FALL, 2019, "3.0", "45");
        takeWithTotal(2, "CSE101", Term.SPRING, 2020, "3.0", "81");

        List<CourseResult> results = resolveResults();

        assertEquals(Optional.of(LetterGrade.R), results.get(0).getGrade());
        assertEquals(Optional.of(LetterGrade.B), results.get(1).getGrade());
        assertEquals(cgpa("3.00"), summarize().getCgpa());
    }

    @Test
    public void aWithdrawalStaysWhenTheCourseIsRetaken() {
        takeWithSpecialGrade(1, "CSE101", Term.FALL, 2019, "3.0", LetterGrade.W);
        takeWithTotal(2, "CSE101", Term.SPRING, 2020, "3.0", "81");

        assertEquals(Optional.of(LetterGrade.W), resolveResults().get(0).getGrade());
    }

    @Test
    public void onlyTheLatestOfSeveralAttemptsCounts() {
        takeWithTotal(1, "CSE101", Term.FALL, 2019, "3.0", "40");
        takeWithTotal(2, "CSE101", Term.SPRING, 2020, "3.0", "55");
        takeWithTotal(3, "CSE101", Term.SUMMER, 2020, "3.0", "97");

        List<CourseResult> results = resolveResults();

        assertEquals(Optional.of(LetterGrade.R), results.get(0).getGrade());
        assertEquals(Optional.of(LetterGrade.R), results.get(1).getGrade());
        assertEquals(Optional.of(LetterGrade.A_PLUS), results.get(2).getGrade());
        assertEquals(cgpa("4.00"), summarize().getCgpa());
    }

    @Test
    public void pendingResultsAreLeftOut() {
        takeWithTotal(1, "CSE101", Term.SPRING, 2020, "3.0", "92");
        takeWithoutResult(2, "MAT101", Term.SPRING, 2020, "3.0");

        assertEquals(Optional.empty(), resolveResults().get(1).getGrade());
        assertEquals(cgpa("4.00"), summarize().getCgpa());
    }

    @Test
    public void thereIsNoCgpaUntilAResultCounts() {
        takeWithSpecialGrade(1, "CSE101", Term.SPRING, 2020, "3.0", LetterGrade.I);
        takeWithoutResult(2, "MAT101", Term.SPRING, 2020, "3.0");

        assertEquals(Optional.empty(), summarize().getCgpa());
    }

    @Test
    public void cgpaRoundsHalfUp() {
        takeWithTotal(1, "CSE101", Term.SPRING, 2020, "3.0", "88");
        takeWithTotal(2, "MAT101", Term.SPRING, 2020, "1.0", "61");

        assertEquals(cgpa("3.03"), summarize().getCgpa());
    }

    @Test
    public void resultsAreInSemesterOrder() {
        Course laterCourse = takeWithTotal(1, "MAT101", Term.SUMMER, 2020, "3.0", "80");
        Course earlierCourse = takeWithTotal(2, "CSE101", Term.SPRING, 2020, "3.0", "80");

        List<CourseResult> results = resolveResults();

        assertEquals(earlierCourse.getId(), results.get(0).getCourse().getId());
        assertEquals(laterCourse.getId(), results.get(1).getCourse().getId());
    }
}
