package com.result.util;

import com.result.config.AcademicConfig;
import com.result.config.DisplayConfig;
import com.result.model.CourseCredits;
import com.result.model.LetterGrade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Optional;

public final class DisplayFormats {

    // Refuses dates that do not exist, such as 31-02-1980.
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DisplayConfig.DATE_PATTERN).withResolverStyle(ResolverStyle.STRICT);

    private static final String BLANK = "";
    private static final String THEORY_AND_LAB_FORMAT = "%s (theory %s, lab %s)";
    private static final String THEORY_ONLY_FORMAT = "%s (theory only)";
    private static final String LAB_ONLY_FORMAT = "%s (lab only)";
    private static final String CREDIT_SUM_FORMAT = "%s (%s + %s)";
    private static final String LAB_CREDIT_FORMAT = "%s (lab)";

    private DisplayFormats() {}

    public static String formatNumber(BigDecimal value) {
        return value == null ? BLANK : value.stripTrailingZeros().toPlainString();
    }

    public static String formatNumber(Optional<BigDecimal> value) {
        return formatNumber(value.orElse(null));
    }

    public static String formatDate(LocalDate date) {
        return DATE_FORMATTER.format(date);
    }

    public static String formatCredit(BigDecimal credit) {
        return credit.setScale(AcademicConfig.CREDIT_SCALE, AcademicConfig.ROUNDING_MODE).toPlainString();
    }

    public static String formatCredits(CourseCredits credits) {
        String total = formatCredit(credits.getTotal());
        if (!credits.hasLab()) {
            return String.format(THEORY_ONLY_FORMAT, total);
        }

        if (!credits.hasTheory()) {
            return String.format(LAB_ONLY_FORMAT, total);
        }

        return String.format(THEORY_AND_LAB_FORMAT, total, formatCredit(credits.getTheory()), formatCredit(credits.getLab()));
    }

    /**
     * Returns a short form of the credits for table cells, such as "4.5 (3.0 + 1.5)", "1.0 (lab)", or "3.0".
     */
    public static String formatCreditSum(CourseCredits credits) {
        String total = formatCredit(credits.getTotal());
        if (!credits.hasLab()) {
            return total;
        }

        if (!credits.hasTheory()) {
            return String.format(LAB_CREDIT_FORMAT, total);
        }

        return String.format(CREDIT_SUM_FORMAT, total, formatCredit(credits.getTheory()), formatCredit(credits.getLab()));
    }

    public static String formatGrade(Optional<LetterGrade> grade) {
        return grade.map(LetterGrade::getSymbol).orElse(BLANK);
    }

    public static String formatGradePoint(Optional<LetterGrade> grade) {
        if (!grade.isPresent()) {
            return BLANK;
        }

        return grade.get().getGradePoint().map(DisplayFormats::formatGradePointValue).orElse(DisplayConfig.NOT_APPLICABLE);
    }

    public static String formatGradePointValue(BigDecimal gradePoint) {
        return gradePoint.setScale(AcademicConfig.GRADE_POINT_SCALE, AcademicConfig.ROUNDING_MODE).toPlainString();
    }

    public static String formatCgpa(Optional<BigDecimal> cgpa) {
        return cgpa.map(value -> value.setScale(AcademicConfig.CGPA_SCALE, AcademicConfig.ROUNDING_MODE).toPlainString())
            .orElse(DisplayConfig.NOT_APPLICABLE);
    }

    /**
     * Reads the number at the start of text formatted by this class, for sorting: "4.5 (3.0 + 1.5)" gives 4.5, and blank text or a dash gives an empty result.
     */
    public static Optional<BigDecimal> parseNumber(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Optional.empty();
        }

        try {
            return Optional.of(new BigDecimal(text.trim().split(" ")[0]));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
