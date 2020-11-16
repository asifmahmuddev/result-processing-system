package com.result.model;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * A course attempt with its final grade, which is empty while the result is pending.
 */
public final class CourseResult {

    public static final Comparator<CourseResult> OLDEST_FIRST = Comparator.comparing(CourseResult::getCourse, Course.OLDEST_FIRST);

    private final Course course;
    private final Enrollment enrollment;
    private final LetterGrade grade;

    public CourseResult(Course course, Enrollment enrollment, LetterGrade grade) {
        this.course = Objects.requireNonNull(course, "course");
        this.enrollment = Objects.requireNonNull(enrollment, "enrollment");
        this.grade = grade;
    }

    public Course getCourse() {
        return course;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public Optional<LetterGrade> getGrade() {
        return Optional.ofNullable(grade);
    }

    public Optional<BigDecimal> getTotal() {
        return course.calculateTotal(enrollment.getMarks());
    }

    /**
     * Returns gpacr: the course credit when the grade is used in the CGPA, and 0 otherwise.
     */
    public BigDecimal getCgpaCredit() {
        return grade != null && grade.isCountedInCgpa() ? course.getCredit() : BigDecimal.ZERO;
    }

    /**
     * Returns gp: gpacr times the grade point.
     */
    public BigDecimal getGradePoints() {
        return getGrade().flatMap(LetterGrade::getGradePoint).map(getCgpaCredit()::multiply).orElse(BigDecimal.ZERO);
    }

    public BigDecimal getEarnedCredit() {
        return grade != null && grade.earnsCredit() ? course.getCredit() : BigDecimal.ZERO;
    }
}
