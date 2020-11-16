package com.result.service;

import com.result.config.ValidationRule;
import com.result.model.CourseCredits;
import com.result.model.Gender;
import com.result.model.MarkComponent;
import com.result.model.MarkScheme;
import com.result.model.Profile;
import com.result.support.TestData;
import com.result.util.DisplayFormats;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static com.result.support.TestData.date;
import static com.result.support.ValidationAssertions.assertRejected;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class InputValidatorTest {

    private static final BigDecimal TEN = new BigDecimal("10");

    @Test
    public void textIsTrimmedAndChecked() throws Exception {
        assertEquals("Ruth Hale", InputValidator.requireText("  Ruth Hale ", ValidationRule.PERSON_NAME, "Name"));
        assertRejected("Name is required.", () -> InputValidator.requireText("   ", ValidationRule.PERSON_NAME, "Name"));
        assertRejected(ValidationRule.PERSON_NAME.getErrorMessage("Name"), () -> InputValidator.requireText("R", ValidationRule.PERSON_NAME, "Name"));
    }

    @Test
    public void namesAcceptLettersApostrophesAndHyphens() throws Exception {
        assertEquals("Zoë O'Neil-Hart", InputValidator.requireText("Zoë O'Neil-Hart", ValidationRule.PERSON_NAME, "Name"));
        assertRejected(ValidationRule.PERSON_NAME.getErrorMessage("Name"), () -> InputValidator.requireText("Tom 2", ValidationRule.PERSON_NAME, "Name"));
    }

    @Test
    public void creditsGoFromHalfToSixInHalfSteps() throws Exception {
        assertEquals(new BigDecimal("0.5"), InputValidator.parseCredit("0.5", "Credit"));
        assertEquals(new BigDecimal("3.0"), InputValidator.parseCredit("3", "Credit"));
        assertEquals(new BigDecimal("6.0"), InputValidator.parseCredit("6.0", "Credit"));
        String rangeMessage = "Credit must be from 0.5 to 6.0 in steps of 0.5.";
        assertRejected(rangeMessage, () -> InputValidator.parseCredit("0", "Credit"));
        assertRejected(rangeMessage, () -> InputValidator.parseCredit("6.5", "Credit"));
        assertRejected(rangeMessage, () -> InputValidator.parseCredit("1.2", "Credit"));
        assertRejected(rangeMessage, () -> InputValidator.parseCredit("10", "Credit"));
        String formatMessage = ValidationRule.CREDIT.getErrorMessage("Credit");
        assertRejected(formatMessage, () -> InputValidator.parseCredit("0.75", "Credit"));
        assertRejected(formatMessage, () -> InputValidator.parseCredit("three", "Credit"));
    }

    @Test
    public void courseCreditsAreTheTheoryAndLabAddedTogether() throws Exception {
        CourseCredits both = InputValidator.parseCourseCredits(new CourseCreditsInput(true, "3", true, "1.5"));
        CourseCredits labOnly = InputValidator.parseCourseCredits(new CourseCreditsInput(false, "9", true, " 1 "));

        assertEquals(new BigDecimal("4.5"), both.getTotal());
        assertEquals(new BigDecimal("1.0"), labOnly.getTotal());
        assertEquals(new BigDecimal("0.0"), labOnly.getTheory());
        assertRejected("Choose theory, lab, or both.", () -> InputValidator.parseCourseCredits(new CourseCreditsInput(false, "3", false, "1")));
        assertRejected("Lab credits is required.", () -> InputValidator.parseCourseCredits(new CourseCreditsInput(true, "3", true, "")));
        assertRejected(
            "Theory credits must be from 0.5 to 6.0 in steps of 0.5.", () -> InputValidator.parseCourseCredits(new CourseCreditsInput(true, "0", false, ""))
        );
        assertRejected("The theory and lab credits add up to 6.5, but a course can have at most 6.0.", () -> InputValidator.parseCourseCredits(
            new CourseCreditsInput(true, "4", true, "2.5")
        ));
    }

    @Test
    public void sectionsGoFromOneToNinetyNine() throws Exception {
        assertEquals(1, InputValidator.parseSection("1"));
        assertEquals(99, InputValidator.parseSection("99"));
        assertRejected("Section must be from 1 to 99.", () -> InputValidator.parseSection("0"));
        assertRejected("Section must be from 1 to 99.", () -> InputValidator.parseSection("100"));
        assertRejected("Section must be from 1 to 99.", () -> InputValidator.parseSection("99999999999999999999"));
        assertRejected(ValidationRule.WHOLE_NUMBER.getErrorMessage("Section"), () -> InputValidator.parseSection("-1"));
    }

    @Test
    public void yearsGoFrom2000ToOneYearAfterTheCurrentYear() throws Exception {
        int maximumYear = InputValidator.getMaximumYear();
        assertEquals(2000, InputValidator.parseYear("2000"));
        assertEquals(maximumYear, InputValidator.parseYear(String.valueOf(maximumYear)));
        String rangeMessage = "Year must be from 2000 to " + maximumYear + ".";
        assertRejected(rangeMessage, () -> InputValidator.parseYear("1999"));
        assertRejected(rangeMessage, () -> InputValidator.parseYear(String.valueOf(maximumYear + 1)));
        assertRejected(ValidationRule.YEAR.getErrorMessage("Year"), () -> InputValidator.parseYear("20"));
    }

    @Test
    public void marksGoFromZeroToTheMaximumWithTwoDecimals() throws Exception {
        assertEquals(new BigDecimal("0.00"), InputValidator.parseMark("0", "Quiz I", TEN));
        assertEquals(new BigDecimal("8.25"), InputValidator.parseMark(" 8.25 ", "Quiz I", TEN));
        assertEquals(new BigDecimal("10.00"), InputValidator.parseMark("10", "Quiz I", TEN));
        assertRejected("Quiz I must be from 0 to 10.", () -> InputValidator.parseMark("10.01", "Quiz I", TEN));
        assertRejected("Quiz I must be from 0 to 10.", () -> InputValidator.parseMark("1000", "Quiz I", TEN));
        String formatMessage = ValidationRule.MARK.getErrorMessage("Quiz I");
        assertRejected(formatMessage, () -> InputValidator.parseMark("8.255", "Quiz I", TEN));
        assertRejected(formatMessage, () -> InputValidator.parseMark("-1", "Quiz I", TEN));
        assertRejected(formatMessage, () -> InputValidator.parseMark("ten", "Quiz I", TEN));
    }

    @Test
    public void aBlankMarkClearsTheMark() throws Exception {
        assertNull(InputValidator.parseMark("", "Quiz I", TEN));
        assertNull(InputValidator.parseMark("  ", "Quiz I", TEN));
        assertNull(InputValidator.parseMark(null, "Quiz I", TEN));
    }

    @Test
    public void aDateOfBirthIsARealDateGivingAnAgeOfEighteenToOneHundred() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate youngest = today.minusYears(18);
        LocalDate oldest = today.minusYears(101).plusDays(1);
        assertEquals(date("05-03-1980"), InputValidator.parseDateOfBirth(" 05-03-1980 "));
        assertEquals(youngest, InputValidator.parseDateOfBirth(DisplayFormats.formatDate(youngest)));
        assertEquals(oldest, InputValidator.parseDateOfBirth(DisplayFormats.formatDate(oldest)));
        String ageMessage = "Date of birth must give an age of 18 to 100 years.";
        assertRejected(ageMessage, () -> InputValidator.parseDateOfBirth(DisplayFormats.formatDate(youngest.plusDays(1))));
        assertRejected(ageMessage, () -> InputValidator.parseDateOfBirth(DisplayFormats.formatDate(oldest.minusDays(1))));
        assertRejected("Date of birth 31-02-1980 is not a real date.", () -> InputValidator.parseDateOfBirth("31-02-1980"));
        String formatMessage = ValidationRule.DATE.getErrorMessage("Date of birth");
        assertRejected(formatMessage, () -> InputValidator.parseDateOfBirth("birthday"));
        assertRejected(formatMessage, () -> InputValidator.parseDateOfBirth("05-03"));
        assertRejected("Date of birth is required.", () -> InputValidator.parseDateOfBirth(""));
    }

    @Test
    public void emailAndPhoneAreOptionalButMustBeValidWhenGiven() throws Exception {
        Profile profile = InputValidator.parseProfile(new ProfileInput(" Ruth Hale ", "12-06-1971", Gender.FEMALE, "", " ", null));
        assertEquals("Ruth Hale", profile.getName());
        assertEquals(Optional.empty(), profile.getEmail());
        assertEquals(Optional.empty(), profile.getPhone());

        Profile contactable =
            InputValidator.parseProfile(new ProfileInput("Ruth Hale", "12-06-1971", Gender.FEMALE, "ruth.hale@example.com", "+1 555-0100", null));
        assertEquals(Optional.of("ruth.hale@example.com"), contactable.getEmail());
        assertEquals(Optional.of("+1 555-0100"), contactable.getPhone());

        assertRejected(ValidationRule.EMAIL.getErrorMessage("Email"), () -> InputValidator.parseProfile(
            new ProfileInput("Ruth Hale", "12-06-1971", Gender.FEMALE, "ruth.hale@example", "", null)
        ));
        assertRejected(ValidationRule.PHONE.getErrorMessage("Phone"), () -> InputValidator.parseProfile(
            new ProfileInput("Ruth Hale", "12-06-1971", Gender.FEMALE, "", "555", null)
        ));
        assertRejected("Choose a gender.", () -> InputValidator.parseProfile(new ProfileInput("Ruth Hale", "12-06-1971", null, "", "", null)));
    }

    @Test
    public void aMarkSchemeIsReadWhenItsMaximumsAddUpToOneHundred() throws Exception {
        MarkScheme scheme = InputValidator.parseMarkScheme(new MarkSchemeInput("4", "3", "10", "20", "0", "50", "20", "5"), TestData.THEORY_AND_LAB);

        assertEquals(4, scheme.getQuizCount());
        assertEquals(3, scheme.getCountedQuizCount());
        assertEquals(0, scheme.getMaximum(MarkComponent.MID_TERM_2));
        assertEquals(20, scheme.getMaximum(MarkComponent.LAB));
        assertEquals(5, scheme.getMaximum(MarkComponent.EXTRA));
        assertRejected("The maximums of the quiz mark, mid terms, final, and lab add up to 90; they must add up to 100.", () -> InputValidator.parseMarkScheme(
            new MarkSchemeInput("3", "2", "10", "20", "20", "40", "0", "0"), TestData.THEORY_ONLY
        ));
    }

    @Test
    public void withoutQuizzesTheQuizFieldsAreIgnored() throws Exception {
        MarkScheme scheme = InputValidator.parseMarkScheme(new MarkSchemeInput("0", "", "x", "30", "30", "40", "0", "0"), TestData.THEORY_ONLY);

        assertEquals(0, scheme.getQuizCount());
        assertEquals(0, scheme.getMaximum(MarkComponent.QUIZ));
        assertRejected("Counted quizzes must be from 1 to 3.", () -> InputValidator.parseMarkScheme(
            new MarkSchemeInput("3", "4", "10", "20", "20", "50", "0", "0"), TestData.THEORY_ONLY
        ));
        assertRejected("Quizzes must be from 0 to 10.", () -> InputValidator.parseMarkScheme(
            new MarkSchemeInput("11", "1", "10", "20", "20", "50", "0", "0"), TestData.THEORY_ONLY
        ));
    }

    @Test
    public void onlyACourseWithALabHasALabMaximum() throws Exception {
        MarkScheme withoutLab = InputValidator.parseMarkScheme(new MarkSchemeInput("3", "2", "10", "20", "20", "50", "15", "0"), TestData.THEORY_ONLY);

        assertEquals(0, withoutLab.getMaximum(MarkComponent.LAB));
        assertRejected("Lab maximum must be from 1 to 100.", () -> InputValidator.parseMarkScheme(
            new MarkSchemeInput("3", "2", "10", "20", "20", "50", "0", "0"), TestData.THEORY_AND_LAB
        ));
    }

    @Test
    public void aLabOnlyCourseCanHaveQuizzesButNoMidTermsOrFinal() throws Exception {
        MarkScheme labOnly = InputValidator.parseMarkScheme(new MarkSchemeInput("3", "2", "20", "20", "20", "50", "80", "5"), TestData.LAB_ONLY);

        assertEquals(3, labOnly.getQuizCount());
        assertEquals(20, labOnly.getMaximum(MarkComponent.QUIZ));
        assertEquals(0, labOnly.getMaximum(MarkComponent.MID_TERM_1));
        assertEquals(0, labOnly.getMaximum(MarkComponent.FINAL));
        assertEquals(80, labOnly.getMaximum(MarkComponent.LAB));
        assertEquals(5, labOnly.getMaximum(MarkComponent.EXTRA));
        assertRejected("The maximums of the quiz mark, mid terms, final, and lab add up to 80; they must add up to 100.", () -> InputValidator.parseMarkScheme(
            new MarkSchemeInput("0", "", "", "20", "20", "50", "80", "0"), TestData.LAB_ONLY
        ));
    }

    @Test
    public void aCourseWithTheoryNeedsAMidTermOrTheFinal() {
        String message = "A course with theory needs a maximum above 0 for a mid term or the final.";
        assertRejected(
            message, () -> InputValidator.parseMarkScheme(new MarkSchemeInput("0", "", "", "0", "0", "0", "100", "0"), TestData.THEORY_AND_LAB)
        );
        assertRejected(
            message, () -> InputValidator.parseMarkScheme(new MarkSchemeInput("3", "2", "10", "0", "0", "0", "90", "0"), TestData.THEORY_AND_LAB)
        );
    }

    @Test
    public void passwordsNeedALetterADigitAndNoSpaces() throws Exception {
        assertEquals("abcdefg1", InputValidator.requireNewPassword("abcdefg1", "abcdefg1"));
        String errorMessage = ValidationRule.PASSWORD.getErrorMessage("Password");
        assertRejected(errorMessage, () -> InputValidator.requireNewPassword("abcdefgh", "abcdefgh"));
        assertRejected(errorMessage, () -> InputValidator.requireNewPassword("12345678", "12345678"));
        assertRejected(errorMessage, () -> InputValidator.requireNewPassword("abc def12", "abc def12"));
        assertRejected(errorMessage, () -> InputValidator.requireNewPassword("abc1", "abc1"));
        assertRejected("The two passwords do not match.", () -> InputValidator.requireNewPassword("abcdefg1", "abcdefg2"));
        assertRejected("Password is required.", () -> InputValidator.requireNewPassword("", ""));
    }

    @Test
    public void answersIgnoreCaseAndSurroundingSpaces() {
        assertEquals("york", InputValidator.normalizeAnswer("  YoRk "));
    }

    @Test
    public void aChoiceMustBeMade() {
        assertRejected("Choose a position.", () -> InputValidator.requireChoice(null, "position"));
    }
}
