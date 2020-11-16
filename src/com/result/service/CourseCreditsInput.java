package com.result.service;

public final class CourseCreditsInput {

    private final boolean theory;
    private final String theoryCredit;
    private final boolean lab;
    private final String labCredit;

    public CourseCreditsInput(boolean theory, String theoryCredit, boolean lab, String labCredit) {
        this.theory = theory;
        this.theoryCredit = theoryCredit;
        this.lab = lab;
        this.labCredit = labCredit;
    }

    public boolean hasTheory() {
        return theory;
    }

    public String getTheoryCredit() {
        return theoryCredit;
    }

    public boolean hasLab() {
        return lab;
    }

    public String getLabCredit() {
        return labCredit;
    }
}
