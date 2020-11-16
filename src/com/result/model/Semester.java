package com.result.model;

import java.util.Comparator;
import java.util.Objects;

public final class Semester implements Comparable<Semester> {

    private static final Comparator<Semester> CALENDAR_ORDER = Comparator.comparingInt(Semester::getYear).thenComparing(Semester::getTerm);

    private final Term term;
    private final int year;

    public Semester(Term term, int year) {
        this.term = Objects.requireNonNull(term, "term");
        this.year = year;
    }

    public Term getTerm() {
        return term;
    }

    public int getYear() {
        return year;
    }

    public boolean isAfter(Semester other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(Semester other) {
        return CALENDAR_ORDER.compare(this, other);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof Semester)) {
            return false;
        }

        Semester that = (Semester) other;
        return term == that.term && year == that.year;
    }

    @Override
    public int hashCode() {
        return Objects.hash(term, year);
    }

    @Override
    public String toString() {
        return term.getDisplayName() + " " + year;
    }
}
