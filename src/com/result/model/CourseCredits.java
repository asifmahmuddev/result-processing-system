package com.result.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * The theory and lab credits of a course. A part the course does not have has 0 credits.
 */
public final class CourseCredits {

    private final BigDecimal theory;
    private final BigDecimal lab;

    public CourseCredits(BigDecimal theory, BigDecimal lab) {
        this.theory = Objects.requireNonNull(theory, "theory");
        this.lab = Objects.requireNonNull(lab, "lab");
        if (theory.signum() < 0 || lab.signum() < 0 || getTotal().signum() == 0) {
            throw new IllegalArgumentException("A course needs theory credits, lab credits, or both: " + theory + " and " + lab);
        }
    }

    public BigDecimal getTheory() {
        return theory;
    }

    public BigDecimal getLab() {
        return lab;
    }

    public BigDecimal getTotal() {
        return theory.add(lab);
    }

    public boolean hasTheory() {
        return theory.signum() > 0;
    }

    public boolean hasLab() {
        return lab.signum() > 0;
    }
}
