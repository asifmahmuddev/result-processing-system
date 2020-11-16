package com.result.model;

import java.util.Objects;
import java.util.Optional;

public final class CourseAttempt {

    private final Course course;
    private final Enrollment enrollment;

    public CourseAttempt(Course course, Enrollment enrollment) {
        this.course = Objects.requireNonNull(course, "course");
        this.enrollment = Objects.requireNonNull(enrollment, "enrollment");
        if (course.getId() != enrollment.getCourseId()) {
            throw new IllegalArgumentException("The enrollment is not for course " + course.getId());
        }
    }

    public Course getCourse() {
        return course;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public Optional<LetterGrade> getAssignedGrade() {
        Optional<LetterGrade> specialGrade = enrollment.getSpecialGrade();
        return specialGrade.isPresent() ? specialGrade : course.calculateGrade(enrollment.getMarks());
    }

    public boolean isRetakenBy(CourseAttempt other) {
        return other.course.getCode().equals(course.getCode()) && other.course.getSemester().isAfter(course.getSemester());
    }
}
