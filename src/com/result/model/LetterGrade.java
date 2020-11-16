package com.result.model;

import com.result.config.AcademicConfig;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A+ to F come from the total marks. F and U have a 0 grade point that is used in the CGPA but earn no credit; I, R, and W are not used in the CGPA and
 * earn no credit; P and S are not used in the CGPA but earn credit toward graduation.
 */
public enum LetterGrade {

    A_PLUS("A+", "Excellent", "4.00", "97", true),
    A("A", "Excellent", "4.00", "90", true),
    A_MINUS("A-", "Very Good", "3.70", "87", true),
    B_PLUS("B+", "Good", "3.30", "83", true),
    B("B", "Good", "3.00", "80", true),
    B_MINUS("B-", "Good", "2.70", "77", true),
    C_PLUS("C+", "Fair", "2.30", "73", true),
    C("C", "Fair", "2.00", "70", true),
    C_MINUS("C-", "Fair", "1.70", "67", true),
    D_PLUS("D+", "Passing", "1.30", "63", true),
    D("D", "Passing", "1.00", "60", true),
    F("F", "Fail", "0.00", "0", false),
    U("U", "Unsatisfactory", "0.00", null, false),
    I("I", "Incomplete", null, null, false),
    W("W", "Withdrawn", null, null, false),
    R("R", "Retaken", null, null, false),
    P("P", "Pass", null, null, true),
    S("S", "Satisfactory", null, null, true);

    private static final List<LetterGrade> TEACHER_ASSIGNABLE_GRADES = Collections.unmodifiableList(Arrays.asList(I, W, S, U, P));

    private final String symbol;
    private final String description;
    private final BigDecimal gradePoint;
    private final BigDecimal minimumScore;
    private final boolean earnsCredit;

    LetterGrade(String symbol, String description, String gradePoint, String minimumScore, boolean earnsCredit) {
        this.symbol = symbol;
        this.description = description;
        this.gradePoint = gradePoint == null ? null : new BigDecimal(gradePoint);
        this.minimumScore = minimumScore == null ? null : new BigDecimal(minimumScore);
        this.earnsCredit = earnsCredit;
    }

    public static LetterGrade fromScore(BigDecimal total) {
        if (total.signum() < 0 || total.compareTo(AcademicConfig.MAXIMUM_TOTAL_MARKS) > 0) {
            throw new IllegalArgumentException("Total must be from 0 to " + AcademicConfig.MAXIMUM_TOTAL_MARKS + ": " + total);
        }

        return Arrays.stream(values())
            .filter(grade -> grade.minimumScore != null && total.compareTo(grade.minimumScore) >= 0)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No grade covers the total " + total));
    }

    public static Optional<LetterGrade> fromSymbol(String symbol) {
        return Arrays.stream(values()).filter(grade -> grade.symbol.equals(symbol)).findFirst();
    }

    public static List<LetterGrade> getTeacherAssignableGrades() {
        return TEACHER_ASSIGNABLE_GRADES;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Returns the grade point, which is present only for grades used in the CGPA.
     */
    public Optional<BigDecimal> getGradePoint() {
        return Optional.ofNullable(gradePoint);
    }

    public boolean isCountedInCgpa() {
        return gradePoint != null;
    }

    public boolean earnsCredit() {
        return earnsCredit;
    }

    /**
     * Returns whether this is F or U.
     */
    public boolean isFailing() {
        return isCountedInCgpa() && !earnsCredit;
    }

    public boolean isScoreBased() {
        return minimumScore != null;
    }

    public boolean isTeacherAssignable() {
        return TEACHER_ASSIGNABLE_GRADES.contains(this);
    }
}
