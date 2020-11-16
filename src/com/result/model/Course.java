package com.result.model;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * One section of a course in a semester. The code, title, and credits are copied from the catalog when the section is added, so later catalog changes do not
 * alter past results.
 */
public final class Course {

    public static final Comparator<Course> NEWEST_FIRST =
        Comparator.comparing(Course::getSemester).reversed().thenComparing(Course::getCode).thenComparingInt(Course::getSection);

    public static final Comparator<Course> OLDEST_FIRST =
        Comparator.comparing(Course::getSemester).thenComparing(Course::getCode).thenComparingInt(Course::getSection);

    private final long id;
    private final String teacherId;
    private final String code;
    private final String title;
    private final CourseCredits credits;
    private final int section;
    private final Semester semester;
    private final MarkScheme markScheme;

    public Course(long id, String teacherId, String code, String title, CourseCredits credits, int section, Semester semester, MarkScheme markScheme) {
        this.id = id;
        this.teacherId = Objects.requireNonNull(teacherId, "teacherId");
        this.code = Objects.requireNonNull(code, "code");
        this.title = Objects.requireNonNull(title, "title");
        this.credits = Objects.requireNonNull(credits, "credits");
        this.section = section;
        this.semester = Objects.requireNonNull(semester, "semester");
        this.markScheme = Objects.requireNonNull(markScheme, "markScheme");
    }

    public long getId() {
        return id;
    }

    public String getTeacherId() {
        return teacherId;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public CourseCredits getCredits() {
        return credits;
    }

    public BigDecimal getCredit() {
        return credits.getTotal();
    }

    public int getSection() {
        return section;
    }

    public Semester getSemester() {
        return semester;
    }

    public MarkScheme getMarkScheme() {
        return markScheme;
    }

    public String getDisplayName() {
        return code + " section " + section + ", " + semester;
    }

    /**
     * Returns the course's own code, title, and credits, which may differ from the catalog's current entry for its code.
     */
    public CatalogCourse toCatalogCourse() {
        return new CatalogCourse(code, title, credits);
    }

    public Optional<BigDecimal> calculateTotal(Marks marks) {
        return markScheme.getTotal(marks);
    }

    public Optional<LetterGrade> calculateGrade(Marks marks) {
        return calculateTotal(marks).map(LetterGrade::fromScore);
    }

    public Course withId(long newId) {
        return new Course(newId, teacherId, code, title, credits, section, semester, markScheme);
    }
}
