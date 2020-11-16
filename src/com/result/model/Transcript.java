package com.result.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Transcript {

    private final Student student;
    private final List<CourseResult> results;
    private final CgpaSummary summary;

    public Transcript(Student student, List<CourseResult> results, CgpaSummary summary) {
        this.student = Objects.requireNonNull(student, "student");
        this.results = Collections.unmodifiableList(new ArrayList<>(results));
        this.summary = Objects.requireNonNull(summary, "summary");
    }

    public Student getStudent() {
        return student;
    }

    public List<CourseResult> getResults() {
        return results;
    }

    public CgpaSummary getSummary() {
        return summary;
    }
}
