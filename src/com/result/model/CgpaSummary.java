package com.result.model;

import com.result.config.AcademicConfig;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.stream.Collector;

/**
 * Totals of a student's course results: the grade points (gp), the credits used in the CGPA (gpacr), and the credits earned. CGPA = sum of gp / sum of gpacr.
 */
public final class CgpaSummary {

    private final BigDecimal gradePoints;
    private final BigDecimal cgpaCredits;
    private final BigDecimal earnedCredits;

    private CgpaSummary(BigDecimal gradePoints, BigDecimal cgpaCredits, BigDecimal earnedCredits) {
        this.gradePoints = gradePoints;
        this.cgpaCredits = cgpaCredits;
        this.earnedCredits = earnedCredits;
    }

    public static Collector<CourseResult, ?, CgpaSummary> collector() {
        return Collector.of(Totals::new, Totals::add, Totals::combine, Totals::toSummary);
    }

    public BigDecimal getGradePoints() {
        return gradePoints;
    }

    public BigDecimal getCgpaCredits() {
        return cgpaCredits;
    }

    public BigDecimal getEarnedCredits() {
        return earnedCredits;
    }

    /**
     * Returns the CGPA, which is empty when no result is used in the CGPA.
     */
    public Optional<BigDecimal> getCgpa() {
        if (cgpaCredits.signum() == 0) {
            return Optional.empty();
        }

        return Optional.of(gradePoints.divide(cgpaCredits, AcademicConfig.CGPA_SCALE, AcademicConfig.ROUNDING_MODE));
    }

    private static final class Totals {

        private BigDecimal gradePoints = BigDecimal.ZERO;
        private BigDecimal cgpaCredits = BigDecimal.ZERO;
        private BigDecimal earnedCredits = BigDecimal.ZERO;

        void add(CourseResult result) {
            gradePoints = gradePoints.add(result.getGradePoints());
            cgpaCredits = cgpaCredits.add(result.getCgpaCredit());
            earnedCredits = earnedCredits.add(result.getEarnedCredit());
        }

        Totals combine(Totals other) {
            gradePoints = gradePoints.add(other.gradePoints);
            cgpaCredits = cgpaCredits.add(other.cgpaCredits);
            earnedCredits = earnedCredits.add(other.earnedCredits);
            return this;
        }

        CgpaSummary toSummary() {
            return new CgpaSummary(gradePoints, cgpaCredits, earnedCredits);
        }
    }
}
