package com.result.model;

import java.time.Month;

/**
 * The terms of a year, declared in calendar order, which semesters sort by.
 */
public enum Term {

    SPRING("Spring", Month.JANUARY),
    SUMMER("Summer", Month.MAY),
    FALL("Fall", Month.SEPTEMBER);

    private final String displayName;
    private final Month firstMonth;

    Term(String displayName, Month firstMonth) {
        this.displayName = displayName;
        this.firstMonth = firstMonth;
    }

    /**
     * Returns the term a month falls in: the last term that starts in or before that month.
     */
    public static Term of(Month month) {
        Term containingTerm = SPRING;
        for (Term term : values()) {
            if (month.compareTo(term.firstMonth) >= 0) {
                containingTerm = term;
            }
        }

        return containingTerm;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
