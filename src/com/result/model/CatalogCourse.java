package com.result.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class CatalogCourse {

    private final String code;
    private final String title;
    private final CourseCredits credits;

    public CatalogCourse(String code, String title, CourseCredits credits) {
        this.code = Objects.requireNonNull(code, "code");
        this.title = Objects.requireNonNull(title, "title");
        this.credits = Objects.requireNonNull(credits, "credits");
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

    /**
     * Returns the text shown in course lists, such as "CSE103 - Structured Programming".
     */
    @Override
    public String toString() {
        return code + " - " + title;
    }
}
