package com.result.model;

import java.util.Objects;
import java.util.Optional;

/**
 * A student's place in a course: the marks and, optionally, a special grade the teacher gave in place of the calculated one.
 */
public final class Enrollment {

    private final long courseId;
    private final String studentId;
    private final Marks marks;
    private final LetterGrade specialGrade;

    public Enrollment(long courseId, String studentId, Marks marks, LetterGrade specialGrade) {
        if (specialGrade != null && !specialGrade.isTeacherAssignable()) {
            throw new IllegalArgumentException("A teacher cannot give the grade " + specialGrade.getSymbol());
        }

        this.courseId = courseId;
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        this.marks = Objects.requireNonNull(marks, "marks");
        this.specialGrade = specialGrade;
    }

    public static Enrollment of(long courseId, String studentId) {
        return new Enrollment(courseId, studentId, Marks.NONE, null);
    }

    public long getCourseId() {
        return courseId;
    }

    public String getStudentId() {
        return studentId;
    }

    public Marks getMarks() {
        return marks;
    }

    public Optional<LetterGrade> getSpecialGrade() {
        return Optional.ofNullable(specialGrade);
    }

    public Enrollment withMarks(Marks newMarks) {
        return new Enrollment(courseId, studentId, newMarks, specialGrade);
    }

    public Enrollment withSpecialGrade(LetterGrade newSpecialGrade) {
        return new Enrollment(courseId, studentId, marks, newSpecialGrade);
    }
}
