package com.result.service;

import com.result.model.CgpaSummary;
import com.result.model.CourseAttempt;
import com.result.model.CourseResult;
import com.result.model.LetterGrade;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public final class ResultCalculator {

    private ResultCalculator() {}

    /**
     * Resolves the final grade of each attempt of one student, oldest semester first. An attempt of a course code taken again in a later semester becomes R,
     * unless it is a W; otherwise the teacher's grade is used if one was given, and the grade from the marks if not.
     */
    public static List<CourseResult> resolveResults(List<CourseAttempt> attempts) {
        return attempts.stream()
            .map(attempt -> new CourseResult(attempt.getCourse(), attempt.getEnrollment(), resolveFinalGrade(attempt, attempts)))
            .sorted(CourseResult.OLDEST_FIRST)
            .collect(Collectors.toList());
    }

    public static CgpaSummary summarize(List<CourseResult> results) {
        return results.stream().collect(CgpaSummary.collector());
    }

    private static LetterGrade resolveFinalGrade(CourseAttempt attempt, List<CourseAttempt> allAttempts) {
        Optional<LetterGrade> assignedGrade = attempt.getAssignedGrade();
        if (allAttempts.stream().anyMatch(attempt::isRetakenBy)) {
            return assignedGrade.filter(grade -> grade == LetterGrade.W).orElse(LetterGrade.R);
        }

        return assignedGrade.orElse(null);
    }
}
