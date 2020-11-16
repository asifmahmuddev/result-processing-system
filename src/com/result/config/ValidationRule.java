package com.result.config;

import java.util.regex.Pattern;

public enum ValidationRule {

    ACCOUNT_ID("[A-Za-z0-9][A-Za-z0-9._-]{2,19}", "must be 3 to 20 letters, digits, dots, hyphens, or underscores, starting with a letter or digit."),
    PERSON_NAME("\\p{L}[\\p{L} .'-]{1,39}", "must be 2 to 40 letters, spaces, dots, apostrophes, or hyphens, starting with a letter."),
    PASSWORD("(?=.*\\p{L})(?=.*\\d)\\S{8,30}", "must be 8 to 30 characters with at least one letter and one digit, and no spaces."),
    SECURITY_ANSWER("\\S(.{0,38}\\S)?", "must be 1 to 40 characters."),
    STUDENT_ID("[A-Za-z0-9][A-Za-z0-9-]{2,19}", "must be 3 to 20 letters, digits, or hyphens, starting with a letter or digit."),
    COURSE_CODE("[A-Za-z][A-Za-z0-9]{1,9}", "must be 2 to 10 letters and digits, starting with a letter, such as CSE101."),
    COURSE_TITLE("\\S.{0,58}\\S", "must be 2 to 60 characters."),
    CREDIT("\\d+(\\.\\d)?", "must be a number with at most 1 decimal place, such as 3 or 1.5."),
    WHOLE_NUMBER("\\d+", "must be a whole number."),
    YEAR("\\d{4}", "must be a year with 4 digits."),
    MARK("\\d+(\\.\\d{1,2})?", "must be a number with at most 2 decimal places."),
    DATE("\\d{2}-\\d{2}-\\d{4}", "must be a date written as dd-MM-yyyy, such as 05-03-1980."),
    EMAIL("(?=.{6,60}$)[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}", "must be an email address, such as name@example.com."),
    PHONE("\\+?\\d[\\d -]{5,18}\\d", "must be 7 to 20 digits, spaces, or hyphens, and may start with +.");

    private final Pattern pattern;
    private final String requirement;

    ValidationRule(String regex, String requirement) {
        this.pattern = Pattern.compile(regex);
        this.requirement = requirement;
    }

    public boolean isSatisfiedBy(String value) {
        return value != null && pattern.matcher(value).matches();
    }

    public String getErrorMessage(String fieldName) {
        return fieldName + " " + requirement;
    }
}
