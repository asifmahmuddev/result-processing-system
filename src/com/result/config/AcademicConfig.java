package com.result.config;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The grading scale is defined in LetterGrade, not here.
 */
public final class AcademicConfig {

    // The maximums of a course's quiz mark, mid terms, final, and lab add up to this, and no total goes above it.
    public static final BigDecimal MAXIMUM_TOTAL_MARKS = new BigDecimal("100");
    public static final int MARK_SCALE = 2;
    public static final int MAXIMUM_QUIZ_COUNT = 10;

    public static final int DEFAULT_QUIZ_COUNT = 3;
    public static final int DEFAULT_COUNTED_QUIZ_COUNT = 2;
    public static final int DEFAULT_QUIZ_MAXIMUM = 10;
    public static final int DEFAULT_MID_TERM_MAXIMUM = 20;
    public static final int DEFAULT_FINAL_MAXIMUM = 50;
    public static final int DEFAULT_LAB_COURSE_MID_TERM_MAXIMUM = 15;
    public static final int DEFAULT_LAB_COURSE_FINAL_MAXIMUM = 40;
    public static final int DEFAULT_LAB_MAXIMUM = 20;

    public static final BigDecimal MINIMUM_CREDIT = new BigDecimal("0.5");
    public static final BigDecimal MAXIMUM_CREDIT = new BigDecimal("6.0");
    public static final BigDecimal CREDIT_STEP = new BigDecimal("0.5");
    public static final int CREDIT_SCALE = 1;

    public static final int MINIMUM_SECTION = 1;
    public static final int MAXIMUM_SECTION = 99;

    public static final int MINIMUM_YEAR = 2000;
    // A course's year may be at most this many years after the current year.
    public static final int MAXIMUM_YEARS_AHEAD = 1;

    public static final int GRADE_POINT_SCALE = 2;
    public static final int CGPA_SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    private AcademicConfig() {}
}
