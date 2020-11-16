package com.result.model;

/**
 * The parts of a course's marks. Every part a course uses needs a mark before the grade is calculated, except the optional Extra bonus.
 */
public enum MarkComponent {

    QUIZ("Quiz", true),
    MID_TERM_1("Mid Term I", true),
    MID_TERM_2("Mid Term II", true),
    FINAL("Final", true),
    LAB("Lab", true),
    EXTRA("Extra", false);

    private final String label;
    private final boolean required;

    MarkComponent(String label, boolean required) {
        this.label = label;
        this.required = required;
    }

    public String getLabel() {
        return label;
    }

    public boolean isRequired() {
        return required;
    }
}
