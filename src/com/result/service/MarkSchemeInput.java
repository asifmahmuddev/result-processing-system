package com.result.service;

import com.result.model.MarkComponent;
import com.result.model.MarkScheme;

public final class MarkSchemeInput {

    private final String quizCount;
    private final String countedQuizCount;
    private final String quizMaximum;
    private final String midTerm1Maximum;
    private final String midTerm2Maximum;
    private final String finalMaximum;
    private final String labMaximum;
    private final String extraMaximum;

    public MarkSchemeInput(String quizCount, String countedQuizCount, String quizMaximum, String midTerm1Maximum, String midTerm2Maximum,
        String finalMaximum, String labMaximum, String extraMaximum) {
        this.quizCount = quizCount;
        this.countedQuizCount = countedQuizCount;
        this.quizMaximum = quizMaximum;
        this.midTerm1Maximum = midTerm1Maximum;
        this.midTerm2Maximum = midTerm2Maximum;
        this.finalMaximum = finalMaximum;
        this.labMaximum = labMaximum;
        this.extraMaximum = extraMaximum;
    }

    public static MarkSchemeInput of(MarkScheme scheme) {
        return new MarkSchemeInput(
            String.valueOf(scheme.getQuizCount()),
            String.valueOf(scheme.getCountedQuizCount()),
            String.valueOf(scheme.getMaximum(MarkComponent.QUIZ)),
            String.valueOf(scheme.getMaximum(MarkComponent.MID_TERM_1)),
            String.valueOf(scheme.getMaximum(MarkComponent.MID_TERM_2)),
            String.valueOf(scheme.getMaximum(MarkComponent.FINAL)),
            String.valueOf(scheme.getMaximum(MarkComponent.LAB)),
            String.valueOf(scheme.getMaximum(MarkComponent.EXTRA))
        );
    }

    public String getQuizCount() {
        return quizCount;
    }

    public String getCountedQuizCount() {
        return countedQuizCount;
    }

    public String getQuizMaximum() {
        return quizMaximum;
    }

    public String getMidTerm1Maximum() {
        return midTerm1Maximum;
    }

    public String getMidTerm2Maximum() {
        return midTerm2Maximum;
    }

    public String getFinalMaximum() {
        return finalMaximum;
    }

    public String getLabMaximum() {
        return labMaximum;
    }

    public String getExtraMaximum() {
        return extraMaximum;
    }
}
