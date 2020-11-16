package com.result.model;

import com.result.config.AcademicConfig;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * How a course is marked. The best counted quizzes are averaged into one quiz mark, out of one quiz's maximum; a part with a maximum of 0 is not used; and
 * Extra marks are a bonus.
 */
public final class MarkScheme {

    private final int quizCount;
    private final int countedQuizCount;
    private final int quizMaximum;
    private final int midTerm1Maximum;
    private final int midTerm2Maximum;
    private final int finalMaximum;
    private final int labMaximum;
    private final int extraMaximum;

    public MarkScheme(int quizCount, int countedQuizCount, int quizMaximum, int midTerm1Maximum, int midTerm2Maximum, int finalMaximum,
        int labMaximum, int extraMaximum) {
        boolean validQuizzes = quizCount == 0
            ? countedQuizCount == 0 && quizMaximum == 0
            : countedQuizCount >= 1 && countedQuizCount <= quizCount && quizMaximum > 0;
        if (!validQuizzes || IntStream.of(midTerm1Maximum, midTerm2Maximum, finalMaximum, labMaximum, extraMaximum).anyMatch(maximum -> maximum < 0)) {
            throw new IllegalArgumentException("Invalid quiz counts or a negative maximum");
        }

        this.quizCount = quizCount;
        this.countedQuizCount = countedQuizCount;
        this.quizMaximum = quizMaximum;
        this.midTerm1Maximum = midTerm1Maximum;
        this.midTerm2Maximum = midTerm2Maximum;
        this.finalMaximum = finalMaximum;
        this.labMaximum = labMaximum;
        this.extraMaximum = extraMaximum;
        if (BigDecimal.valueOf(getRequiredMaximumTotal()).compareTo(AcademicConfig.MAXIMUM_TOTAL_MARKS) != 0) {
            throw new IllegalArgumentException("The maximums add up to " + getRequiredMaximumTotal() + ", not " + AcademicConfig.MAXIMUM_TOTAL_MARKS);
        }
    }

    /**
     * Returns the scheme suggested for a new course with these credits.
     */
    public static MarkScheme standard(CourseCredits credits) {
        if (!credits.hasTheory()) {
            return new MarkScheme(0, 0, 0, 0, 0, 0, AcademicConfig.MAXIMUM_TOTAL_MARKS.intValue(), 0);
        }

        if (credits.hasLab()) {
            return new MarkScheme(
                AcademicConfig.DEFAULT_QUIZ_COUNT, AcademicConfig.DEFAULT_COUNTED_QUIZ_COUNT, AcademicConfig.DEFAULT_QUIZ_MAXIMUM,
                AcademicConfig.DEFAULT_LAB_COURSE_MID_TERM_MAXIMUM, AcademicConfig.DEFAULT_LAB_COURSE_MID_TERM_MAXIMUM,
                AcademicConfig.DEFAULT_LAB_COURSE_FINAL_MAXIMUM, AcademicConfig.DEFAULT_LAB_MAXIMUM, 0
            );
        }

        return new MarkScheme(
            AcademicConfig.DEFAULT_QUIZ_COUNT, AcademicConfig.DEFAULT_COUNTED_QUIZ_COUNT, AcademicConfig.DEFAULT_QUIZ_MAXIMUM,
            AcademicConfig.DEFAULT_MID_TERM_MAXIMUM, AcademicConfig.DEFAULT_MID_TERM_MAXIMUM, AcademicConfig.DEFAULT_FINAL_MAXIMUM, 0, 0
        );
    }

    public int getQuizCount() {
        return quizCount;
    }

    /**
     * Returns how many of the best quizzes are averaged into the quiz mark.
     */
    public int getCountedQuizCount() {
        return countedQuizCount;
    }

    /**
     * Returns the highest mark of a part. For QUIZ, it is the maximum of each quiz and of the quiz mark.
     */
    public int getMaximum(MarkComponent component) {
        switch (component) {
            case QUIZ:
                return quizMaximum;
            case MID_TERM_1:
                return midTerm1Maximum;
            case MID_TERM_2:
                return midTerm2Maximum;
            case FINAL:
                return finalMaximum;
            case LAB:
                return labMaximum;
            case EXTRA:
                return extraMaximum;
            default:
                throw new IllegalArgumentException("Unknown part: " + component);
        }
    }

    public BigDecimal getMaximum(MarkItem item) {
        return BigDecimal.valueOf(getMaximum(item.getComponent()));
    }

    public boolean hasQuizzes() {
        return quizCount > 0;
    }

    /**
     * Returns the items a teacher marks, in grade sheet order: the quizzes, then every other part in use.
     */
    public List<MarkItem> getItems() {
        List<MarkItem> items = new ArrayList<>();
        IntStream.rangeClosed(1, quizCount).forEach(number -> items.add(MarkItem.quiz(number)));
        for (MarkComponent component : MarkComponent.values()) {
            if (component != MarkComponent.QUIZ && getMaximum(component) > 0) {
                items.add(MarkItem.of(component));
            }
        }

        return Collections.unmodifiableList(items);
    }

    public boolean includes(MarkItem item) {
        return item.isQuiz() ? item.getQuizNumber() <= quizCount : getMaximum(item.getComponent()) > 0;
    }

    /**
     * Returns the average of the best counted quizzes, which is empty when the scheme has no quizzes or a quiz has no mark yet.
     */
    public Optional<BigDecimal> getQuizMark(Marks marks) {
        if (!hasQuizzes()) {
            return Optional.empty();
        }

        List<BigDecimal> quizMarks = new ArrayList<>();
        for (int number = 1; number <= quizCount; number++) {
            Optional<BigDecimal> mark = marks.getMark(MarkItem.quiz(number));
            if (!mark.isPresent()) {
                return Optional.empty();
            }

            quizMarks.add(mark.get());
        }

        BigDecimal countedSum = quizMarks.stream().sorted(Comparator.reverseOrder()).limit(countedQuizCount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(countedSum.divide(BigDecimal.valueOf(countedQuizCount), AcademicConfig.MARK_SCALE, AcademicConfig.ROUNDING_MODE));
    }

    /**
     * Returns whether every item except Extra has a mark.
     */
    public boolean isComplete(Marks marks) {
        return getItems().stream().filter(item -> item.getComponent().isRequired()).allMatch(item -> marks.getMark(item).isPresent());
    }

    /**
     * Returns the quiz mark plus every other mark, capped at the maximum total marks, or an empty result while the marks are incomplete.
     */
    public Optional<BigDecimal> getTotal(Marks marks) {
        if (!isComplete(marks)) {
            return Optional.empty();
        }

        BigDecimal total = getQuizMark(marks).orElse(BigDecimal.ZERO);
        for (MarkItem item : getItems()) {
            if (!item.isQuiz()) {
                total = total.add(marks.getMark(item).orElse(BigDecimal.ZERO));
            }
        }

        return Optional.of(total.min(AcademicConfig.MAXIMUM_TOTAL_MARKS));
    }

    private int getRequiredMaximumTotal() {
        return quizMaximum + midTerm1Maximum + midTerm2Maximum + finalMaximum + labMaximum;
    }
}
