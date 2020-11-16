package com.result.service;

import com.result.config.AcademicConfig;
import com.result.config.AccountConfig;
import com.result.config.ValidationRule;
import com.result.exception.ValidationException;
import com.result.model.CourseCredits;
import com.result.model.MarkScheme;
import com.result.model.Profile;
import com.result.util.DisplayFormats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class InputValidator {

    private static final String REQUIRED_MESSAGE_FORMAT = "%s is required.";
    private static final String CHOICE_REQUIRED_MESSAGE_FORMAT = "Choose a %s.";
    private static final String PASSWORDS_DIFFER_MESSAGE = "The two passwords do not match.";
    private static final String RANGE_MESSAGE_FORMAT = "%s must be from %s to %s.";
    private static final String STEPPED_RANGE_MESSAGE_FORMAT = "%s must be from %s to %s in steps of %s.";
    private static final String NOT_A_REAL_DATE_MESSAGE_FORMAT = "%s %s is not a real date.";
    private static final String AGE_RANGE_MESSAGE_FORMAT = "%s must give an age of %d to %d years.";
    private static final String MAXIMUMS_TOTAL_MESSAGE_FORMAT =
        "The maximums of the quiz mark, mid terms, final, and lab add up to %d; they must add up to %s.";
    private static final String NO_COURSE_PART_MESSAGE = "Choose theory, lab, or both.";
    private static final String CREDITS_TOTAL_MESSAGE_FORMAT = "The theory and lab credits add up to %s, but a course can have at most %s.";
    private static final String UNUSED_THEORY_MESSAGE = "A course with theory needs a maximum above 0 for a mid term or the final.";

    private static final String PASSWORD_FIELD = "Password";
    private static final String NAME_FIELD = "Name";
    private static final String DATE_OF_BIRTH_FIELD = "Date of birth";
    private static final String EMAIL_FIELD = "Email";
    private static final String PHONE_FIELD = "Phone";
    private static final String GENDER_CHOICE = "gender";
    private static final String THEORY_CREDIT_FIELD = "Theory credits";
    private static final String LAB_CREDIT_FIELD = "Lab credits";
    private static final String SECTION_FIELD = "Section";
    private static final String YEAR_FIELD = "Year";
    private static final String QUIZ_COUNT_FIELD = "Quizzes";
    private static final String COUNTED_QUIZ_COUNT_FIELD = "Counted quizzes";
    private static final String QUIZ_MAXIMUM_FIELD = "Quiz maximum";
    private static final String MID_TERM_1_MAXIMUM_FIELD = "Mid Term I maximum";
    private static final String MID_TERM_2_MAXIMUM_FIELD = "Mid Term II maximum";
    private static final String FINAL_MAXIMUM_FIELD = "Final maximum";
    private static final String LAB_MAXIMUM_FIELD = "Lab maximum";
    private static final String EXTRA_MAXIMUM_FIELD = "Extra maximum";

    private InputValidator() {}

    public static String requireNotBlank(String rawText, String fieldName) throws ValidationException {
        String text = trim(rawText);
        if (text.isEmpty()) {
            throw new ValidationException(String.format(REQUIRED_MESSAGE_FORMAT, fieldName));
        }

        return text;
    }

    public static String requireText(String rawText, ValidationRule rule, String fieldName) throws ValidationException {
        String text = requireNotBlank(rawText, fieldName);
        if (!rule.isSatisfiedBy(text)) {
            throw new ValidationException(rule.getErrorMessage(fieldName));
        }

        return text;
    }

    public static <T> T requireChoice(T choice, String choiceName) throws ValidationException {
        if (choice == null) {
            throw new ValidationException(String.format(CHOICE_REQUIRED_MESSAGE_FORMAT, choiceName));
        }

        return choice;
    }

    /**
     * Checks a new password and its confirmation. Passwords are used exactly as typed, without trimming.
     */
    public static String requireNewPassword(String password, String confirmation) throws ValidationException {
        String typedPassword = password == null ? "" : password;
        if (typedPassword.isEmpty()) {
            throw new ValidationException(String.format(REQUIRED_MESSAGE_FORMAT, PASSWORD_FIELD));
        }

        if (!ValidationRule.PASSWORD.isSatisfiedBy(typedPassword)) {
            throw new ValidationException(ValidationRule.PASSWORD.getErrorMessage(PASSWORD_FIELD));
        }

        if (!typedPassword.equals(confirmation)) {
            throw new ValidationException(PASSWORDS_DIFFER_MESSAGE);
        }

        return typedPassword;
    }

    public static Profile parseProfile(ProfileInput input) throws ValidationException {
        String name = requireText(input.getName(), ValidationRule.PERSON_NAME, NAME_FIELD);
        LocalDate dateOfBirth = parseDateOfBirth(input.getDateOfBirth());
        requireChoice(input.getGender(), GENDER_CHOICE);
        String email = optionalText(input.getEmail(), ValidationRule.EMAIL, EMAIL_FIELD);
        String phone = optionalText(input.getPhone(), ValidationRule.PHONE, PHONE_FIELD);
        return new Profile(name, dateOfBirth, input.getGender(), email, phone);
    }

    public static LocalDate parseDateOfBirth(String rawText) throws ValidationException {
        String text = requireText(rawText, ValidationRule.DATE, DATE_OF_BIRTH_FIELD);
        LocalDate dateOfBirth;
        try {
            dateOfBirth = LocalDate.parse(text, DisplayFormats.DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ValidationException(String.format(NOT_A_REAL_DATE_MESSAGE_FORMAT, DATE_OF_BIRTH_FIELD, text));
        }

        LocalDate today = LocalDate.now();
        boolean oldEnough = !dateOfBirth.plusYears(AccountConfig.MINIMUM_AGE).isAfter(today);
        boolean youngEnough = dateOfBirth.plusYears(AccountConfig.MAXIMUM_AGE + 1).isAfter(today);
        if (!oldEnough || !youngEnough) {
            throw new ValidationException(
                String.format(AGE_RANGE_MESSAGE_FORMAT, DATE_OF_BIRTH_FIELD, AccountConfig.MINIMUM_AGE, AccountConfig.MAXIMUM_AGE)
            );
        }

        return dateOfBirth;
    }

    public static CourseCredits parseCourseCredits(CourseCreditsInput input) throws ValidationException {
        if (!input.hasTheory() && !input.hasLab()) {
            throw new ValidationException(NO_COURSE_PART_MESSAGE);
        }

        BigDecimal noCredit = BigDecimal.ZERO.setScale(AcademicConfig.CREDIT_SCALE);
        BigDecimal theory = input.hasTheory() ? parseCredit(input.getTheoryCredit(), THEORY_CREDIT_FIELD) : noCredit;
        BigDecimal lab = input.hasLab() ? parseCredit(input.getLabCredit(), LAB_CREDIT_FIELD) : noCredit;
        BigDecimal total = theory.add(lab);
        if (total.compareTo(AcademicConfig.MAXIMUM_CREDIT) > 0) {
            throw new ValidationException(
                String.format(CREDITS_TOTAL_MESSAGE_FORMAT, DisplayFormats.formatCredit(total), DisplayFormats.formatCredit(AcademicConfig.MAXIMUM_CREDIT))
            );
        }

        return new CourseCredits(theory, lab);
    }

    public static BigDecimal parseCredit(String rawText, String fieldName) throws ValidationException {
        BigDecimal credit = new BigDecimal(requireText(rawText, ValidationRule.CREDIT, fieldName));
        boolean inRange = credit.compareTo(AcademicConfig.MINIMUM_CREDIT) >= 0 && credit.compareTo(AcademicConfig.MAXIMUM_CREDIT) <= 0;
        if (!inRange || credit.remainder(AcademicConfig.CREDIT_STEP).signum() != 0) {
            throw new ValidationException(
                String.format(
                    STEPPED_RANGE_MESSAGE_FORMAT, fieldName, DisplayFormats.formatCredit(AcademicConfig.MINIMUM_CREDIT),
                    DisplayFormats.formatCredit(AcademicConfig.MAXIMUM_CREDIT), DisplayFormats.formatCredit(AcademicConfig.CREDIT_STEP)
                )
            );
        }

        return credit.setScale(AcademicConfig.CREDIT_SCALE);
    }

    public static int parseSection(String rawText) throws ValidationException {
        return parseWholeNumber(rawText, SECTION_FIELD, AcademicConfig.MINIMUM_SECTION, AcademicConfig.MAXIMUM_SECTION);
    }

    public static int parseYear(String rawText) throws ValidationException {
        BigDecimal year = new BigDecimal(requireText(rawText, ValidationRule.YEAR, YEAR_FIELD));
        return requireRange(year, YEAR_FIELD, AcademicConfig.MINIMUM_YEAR, getMaximumYear());
    }

    public static int getMaximumYear() {
        return Year.now().getValue() + AcademicConfig.MAXIMUM_YEARS_AHEAD;
    }

    /**
     * Reads a mark scheme for a course with these credits. Fields of parts the course does not have are ignored, and so are the counted quizzes and quiz
     * maximum when there are no quizzes.
     */
    public static MarkScheme parseMarkScheme(MarkSchemeInput input, CourseCredits credits) throws ValidationException {
        int highestMaximum = AcademicConfig.MAXIMUM_TOTAL_MARKS.intValue();
        int quizCount = parseWholeNumber(input.getQuizCount(), QUIZ_COUNT_FIELD, 0, AcademicConfig.MAXIMUM_QUIZ_COUNT);
        int countedQuizCount = 0;
        int quizMaximum = 0;
        if (quizCount > 0) {
            countedQuizCount = parseWholeNumber(input.getCountedQuizCount(), COUNTED_QUIZ_COUNT_FIELD, 1, quizCount);
            quizMaximum = parseWholeNumber(input.getQuizMaximum(), QUIZ_MAXIMUM_FIELD, 1, highestMaximum);
        }

        int midTerm1Maximum = 0;
        int midTerm2Maximum = 0;
        int finalMaximum = 0;
        if (credits.hasTheory()) {
            midTerm1Maximum = parseWholeNumber(input.getMidTerm1Maximum(), MID_TERM_1_MAXIMUM_FIELD, 0, highestMaximum);
            midTerm2Maximum = parseWholeNumber(input.getMidTerm2Maximum(), MID_TERM_2_MAXIMUM_FIELD, 0, highestMaximum);
            finalMaximum = parseWholeNumber(input.getFinalMaximum(), FINAL_MAXIMUM_FIELD, 0, highestMaximum);
            if (midTerm1Maximum + midTerm2Maximum + finalMaximum == 0) {
                throw new ValidationException(UNUSED_THEORY_MESSAGE);
            }
        }

        int labMaximum = credits.hasLab() ? parseWholeNumber(input.getLabMaximum(), LAB_MAXIMUM_FIELD, 1, highestMaximum) : 0;
        int extraMaximum = parseWholeNumber(input.getExtraMaximum(), EXTRA_MAXIMUM_FIELD, 0, highestMaximum);
        int maximumTotal = quizMaximum + midTerm1Maximum + midTerm2Maximum + finalMaximum + labMaximum;
        if (maximumTotal != highestMaximum) {
            throw new ValidationException(String.format(MAXIMUMS_TOTAL_MESSAGE_FORMAT, maximumTotal, highestMaximum));
        }

        return new MarkScheme(quizCount, countedQuizCount, quizMaximum, midTerm1Maximum, midTerm2Maximum, finalMaximum, labMaximum, extraMaximum);
    }

    /**
     * Reads one mark, or returns null for blank text, which clears the mark.
     */
    public static BigDecimal parseMark(String rawText, String fieldName, BigDecimal maximum) throws ValidationException {
        String text = trim(rawText);
        if (text.isEmpty()) {
            return null;
        }

        if (!ValidationRule.MARK.isSatisfiedBy(text)) {
            throw new ValidationException(ValidationRule.MARK.getErrorMessage(fieldName));
        }

        BigDecimal mark = new BigDecimal(text);
        if (mark.compareTo(maximum) > 0) {
            throw new ValidationException(String.format(RANGE_MESSAGE_FORMAT, fieldName, 0, DisplayFormats.formatNumber(maximum)));
        }

        return mark.setScale(AcademicConfig.MARK_SCALE);
    }

    /**
     * Returns the answer as it is hashed and compared.
     */
    public static String normalizeAnswer(String answer) {
        return trim(answer).toLowerCase(Locale.ROOT);
    }

    public static String trim(String rawText) {
        return rawText == null ? "" : rawText.trim();
    }

    /**
     * Returns the trimmed text after checking it against the rule, or null when the optional field is left blank.
     */
    private static String optionalText(String rawText, ValidationRule rule, String fieldName) throws ValidationException {
        return trim(rawText).isEmpty() ? null : requireText(rawText, rule, fieldName);
    }

    private static int parseWholeNumber(String rawText, String fieldName, int minimum, int maximum) throws ValidationException {
        BigDecimal number = new BigDecimal(requireText(rawText, ValidationRule.WHOLE_NUMBER, fieldName));
        return requireRange(number, fieldName, minimum, maximum);
    }

    /**
     * Returns the number as an int once it is from the minimum to the maximum. The check is made on the exact value, so text with any number
     * of digits gets the range message.
     */
    private static int requireRange(BigDecimal number, String fieldName, int minimum, int maximum) throws ValidationException {
        if (number.compareTo(BigDecimal.valueOf(minimum)) < 0 || number.compareTo(BigDecimal.valueOf(maximum)) > 0) {
            throw new ValidationException(String.format(RANGE_MESSAGE_FORMAT, fieldName, minimum, maximum));
        }

        return number.intValueExact();
    }
}
