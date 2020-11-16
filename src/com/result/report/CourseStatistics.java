package com.result.report;

import com.result.config.AcademicConfig;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class CourseStatistics {

    private final int studentCount;
    private final int pendingCount;
    private final long passedCount;
    private final long failedCount;
    private final long otherCount;
    private final BigDecimal averageTotal;
    private final BigDecimal highestTotal;
    private final BigDecimal lowestTotal;
    private final Map<LetterGrade, Long> countsByGrade;

    private CourseStatistics(int studentCount, List<BigDecimal> completeTotals, Map<LetterGrade, Long> countsByGrade) {
        long gradedCount = sumCounts(countsByGrade, grade -> true);
        this.studentCount = studentCount;
        this.pendingCount = studentCount - (int) gradedCount;
        this.passedCount = sumCounts(countsByGrade, LetterGrade::earnsCredit);
        this.failedCount = sumCounts(countsByGrade, LetterGrade::isFailing);
        this.otherCount = gradedCount - passedCount - failedCount;
        this.averageTotal = completeTotals.isEmpty()
            ? null
            : completeTotals.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(completeTotals.size()), AcademicConfig.MARK_SCALE, AcademicConfig.ROUNDING_MODE);

        this.highestTotal = completeTotals.stream().max(Comparator.naturalOrder()).orElse(null);
        this.lowestTotal = completeTotals.stream().min(Comparator.naturalOrder()).orElse(null);
        this.countsByGrade = countsByGrade;
    }

    public static CourseStatistics of(List<GradeSheetEntry> entries) {
        List<BigDecimal> completeTotals = entries.stream()
            .map(GradeSheetEntry::getTotal)
            .filter(Optional::isPresent)
            .map(Optional::get)
            .collect(Collectors.toList());
        Map<LetterGrade, Long> countsByGrade = entries.stream()
            .map(GradeSheetEntry::getGrade)
            .filter(Optional::isPresent)
            .map(Optional::get)
            .collect(Collectors.groupingBy(Function.identity(), () -> new EnumMap<>(LetterGrade.class), Collectors.counting()));

        return new CourseStatistics(entries.size(), completeTotals, countsByGrade);
    }

    private static long sumCounts(Map<LetterGrade, Long> countsByGrade, Predicate<LetterGrade> condition) {
        return countsByGrade.entrySet().stream().filter(entry -> condition.test(entry.getKey())).mapToLong(Map.Entry::getValue).sum();
    }

    public int getStudentCount() {
        return studentCount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    /**
     * Returns the number of students with A+ to D, P, or S.
     */
    public long getPassedCount() {
        return passedCount;
    }

    /**
     * Returns the number of students with F or U.
     */
    public long getFailedCount() {
        return failedCount;
    }

    /**
     * Returns the number of students with I, W, or R.
     */
    public long getOtherCount() {
        return otherCount;
    }

    public Optional<BigDecimal> getAverageTotal() {
        return Optional.ofNullable(averageTotal);
    }

    public Optional<BigDecimal> getHighestTotal() {
        return Optional.ofNullable(highestTotal);
    }

    public Optional<BigDecimal> getLowestTotal() {
        return Optional.ofNullable(lowestTotal);
    }

    public long countOf(LetterGrade grade) {
        return countsByGrade.getOrDefault(grade, 0L);
    }
}
