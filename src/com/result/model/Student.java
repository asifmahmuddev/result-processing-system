package com.result.model;

import java.util.Objects;

/**
 * A student, shared by every course the student takes.
 */
public final class Student {

    private final String studentId;
    private final String name;

    public Student(String studentId, String name) {
        this.studentId = Objects.requireNonNull(studentId, "studentId");
        this.name = Objects.requireNonNull(name, "name");
    }

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return name + " (" + studentId + ")";
    }

    public Student withName(String newName) {
        return new Student(studentId, newName);
    }
}
