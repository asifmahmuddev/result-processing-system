package com.result.model;

public enum SecurityQuestion {

    CHILDHOOD_NAME("What is your childhood name?"),
    FAVOURITE_FOOD("What is your favourite food?"),
    FAVOURITE_COLOUR("What is your favourite colour?"),
    FIRST_SCHOOL("What was the name of your first school?"),
    BIRTH_CITY("In which city were you born?");

    private final String text;

    SecurityQuestion(String text) {
        this.text = text;
    }

    @Override
    public String toString() {
        return text;
    }
}
