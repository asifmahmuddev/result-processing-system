package com.result.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * One row of a course's grade sheet. The CGPA covers all of the student's courses.
 */
public final class GradeSheetEntry {

    private final Student student;
    private final Course course;
    private final Enrollment enrollment;
    private final LetterGrade grade;
    private final BigDecimal cgpa;

    public GradeSheetEntry(Student student, Course course, Enrollment enrollment, LetterGrade grade, BigDecimal cgpa) {
        this.student = Objects.requireNonNull(student, "student");
        this.course = Objects.requireNonNull(course, "course");
        this.enrollment = Objects.requireNonNull(enrollment, "enrollment");
        this.grade = grade;
        this.cgpa = cgpa;
    }

    public Student getStudent() {
        return student;
    }

    public String getStudentId() {
        return student.getStudentId();
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public Marks getMarks() {
        return enrollment.getMarks();
    }

    public Optional<BigDecimal> getQuizMark() {
        return course.getMarkScheme().getQuizMark(getMarks());
    }

    public Optional<BigDecimal> getTotal() {
        return course.calculateTotal(getMarks());
    }

    /**
     * Returns the final grade, which is empty while the result is pending.
     */
    public Optional<LetterGrade> getGrade() {
        return Optional.ofNullable(grade);
    }

    /**
     * Returns the CGPA, which is empty when no result is used in the CGPA yet.
     */
    public Optional<BigDecimal> getCgpa() {
        return Optional.ofNullable(cgpa);
    }
}
