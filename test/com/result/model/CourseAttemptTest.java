package com.result.model;

import com.result.support.TestData;
import org.junit.Test;

import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CourseAttemptTest {

    private static final Course COURSE = TestData.course(1, "MAT101", Term.SPRING, 2020, "3");

    private static CourseAttempt attempt(Marks marks, LetterGrade specialGrade) {
        return new CourseAttempt(COURSE, new Enrollment(COURSE.getId(), "100001", marks, specialGrade));
    }

    @Test
    public void completeMarksGiveTheCalculatedGrade() {
        assertEquals(Optional.of(LetterGrade.B_PLUS), attempt(TestData.totalOf("85"), null).getAssignedGrade());
    }

    @Test
    public void aTeachersGradeReplacesTheCalculatedOne() {
        assertEquals(Optional.of(LetterGrade.I), attempt(TestData.totalOf("85"), LetterGrade.I).getAssignedGrade());
    }

    @Test
    public void incompleteMarksGiveNoGrade() {
        assertEquals(Optional.empty(), attempt(Marks.NONE, null).getAssignedGrade());
    }

    @Test
    public void aLaterAttemptAtTheSameCodeRetakesTheCourse() {
        CourseAttempt first = attempt(Marks.NONE, null);
        Course laterCourse = TestData.course(2, "MAT101", Term.FALL, 2020, "3");
        CourseAttempt later = new CourseAttempt(laterCourse, Enrollment.of(laterCourse.getId(), "100001"));
        Course otherCourse = TestData.course(3, "ENG101", Term.FALL, 2020, "3");
        CourseAttempt other = new CourseAttempt(otherCourse, Enrollment.of(otherCourse.getId(), "100001"));

        assertTrue(first.isRetakenBy(later));
        assertFalse(later.isRetakenBy(first));
        assertFalse(first.isRetakenBy(other));
    }

    @Test(expected = IllegalArgumentException.class)
    public void theEnrollmentMustBelongToTheCourse() {
        new CourseAttempt(COURSE, Enrollment.of(99, "100001"));
    }
}
