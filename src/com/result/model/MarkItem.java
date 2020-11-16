package com.result.model;

import java.util.Objects;

/**
 * One mark a teacher enters: a numbered quiz, such as Quiz II, or another part, such as Final.
 */
public final class MarkItem {

    private static final int NOT_A_QUIZ = 0;
    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    private final MarkComponent component;
    private final int quizNumber;

    private MarkItem(MarkComponent component, int quizNumber) {
        this.component = component;
        this.quizNumber = quizNumber;
    }

    public static MarkItem quiz(int quizNumber) {
        if (quizNumber < 1) {
            throw new IllegalArgumentException("Quizzes are numbered from 1: " + quizNumber);
        }

        return new MarkItem(MarkComponent.QUIZ, quizNumber);
    }

    public static MarkItem of(MarkComponent component) {
        if (Objects.requireNonNull(component, "component") == MarkComponent.QUIZ) {
            throw new IllegalArgumentException("A quiz needs a number");
        }

        return new MarkItem(component, NOT_A_QUIZ);
    }

    public MarkComponent getComponent() {
        return component;
    }

    public boolean isQuiz() {
        return component == MarkComponent.QUIZ;
    }

    /**
     * Returns the quiz number, which is 0 for every other part.
     */
    public int getQuizNumber() {
        return quizNumber;
    }

    public String getLabel() {
        return isQuiz() ? component.getLabel() + " " + getShortLabel() : component.getLabel();
    }

    /**
     * Returns the quiz number in Roman numerals, such as "III", or the full label of every other part.
     */
    public String getShortLabel() {
        return isQuiz() ? toRomanNumeral(quizNumber) : component.getLabel();
    }

    private static String toRomanNumeral(int number) {
        StringBuilder numeral = new StringBuilder();
        int remainder = number;
        for (int index = 0; index < ROMAN_VALUES.length; index++) {
            while (remainder >= ROMAN_VALUES[index]) {
                numeral.append(ROMAN_SYMBOLS[index]);
                remainder -= ROMAN_VALUES[index];
            }
        }

        return numeral.toString();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof MarkItem)) {
            return false;
        }

        MarkItem otherItem = (MarkItem) other;
        return component == otherItem.component && quizNumber == otherItem.quizNumber;
    }

    @Override
    public int hashCode() {
        return Objects.hash(component, quizNumber);
    }

    @Override
    public String toString() {
        return getLabel();
    }
}
