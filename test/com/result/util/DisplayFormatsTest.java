package com.result.util;

import com.result.config.DisplayConfig;
import com.result.model.LetterGrade;
import com.result.support.TestData;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.Assert.assertEquals;

public class DisplayFormatsTest {

    @Test
    public void numbersDropTrailingZeros() {
        assertEquals("8.5", DisplayFormats.formatNumber(new BigDecimal("8.50")));
        assertEquals("100", DisplayFormats.formatNumber(new BigDecimal("100.00")));
        assertEquals("0", DisplayFormats.formatNumber(new BigDecimal("0.00")));
        assertEquals("", DisplayFormats.formatNumber((BigDecimal) null));
    }

    @Test
    public void creditsShowOneDecimal() {
        assertEquals("3.0", DisplayFormats.formatCredit(new BigDecimal("3")));
        assertEquals("1.5", DisplayFormats.formatCredit(new BigDecimal("1.50")));
    }

    @Test
    public void courseCreditsShowTheirParts() {
        assertEquals("4.5 (theory 3.0, lab 1.5)", DisplayFormats.formatCredits(TestData.credits("3.0", "1.5")));
        assertEquals("1.0 (lab only)", DisplayFormats.formatCredits(TestData.credits("0", "1")));
        assertEquals("3.0 (theory only)", DisplayFormats.formatCredits(TestData.THEORY_ONLY));
        assertEquals("4.5 (3.0 + 1.5)", DisplayFormats.formatCreditSum(TestData.credits("3.0", "1.5")));
        assertEquals("1.0 (lab)", DisplayFormats.formatCreditSum(TestData.LAB_ONLY));
        assertEquals("3.0", DisplayFormats.formatCreditSum(TestData.THEORY_ONLY));
    }

    @Test
    public void gradePointsShowTwoDecimalsOrADash() {
        assertEquals("4.00", DisplayFormats.formatGradePoint(Optional.of(LetterGrade.A_PLUS)));
        assertEquals("0.00", DisplayFormats.formatGradePoint(Optional.of(LetterGrade.F)));
        assertEquals(DisplayConfig.NOT_APPLICABLE, DisplayFormats.formatGradePoint(Optional.of(LetterGrade.W)));
        assertEquals("", DisplayFormats.formatGradePoint(Optional.<LetterGrade>empty()));
    }

    @Test
    public void cgpaShowsTwoDecimalsOrADash() {
        assertEquals("3.10", DisplayFormats.formatCgpa(Optional.of(new BigDecimal("3.1"))));
        assertEquals(DisplayConfig.NOT_APPLICABLE, DisplayFormats.formatCgpa(Optional.<BigDecimal>empty()));
    }

    @Test
    public void theDashIsAnEmDash() {
        assertEquals(1, DisplayConfig.NOT_APPLICABLE.length());
        assertEquals(0x2014, DisplayConfig.NOT_APPLICABLE.charAt(0));
    }

    @Test
    public void formattedNumbersCanBeReadBackForSorting() {
        assertEquals(Optional.of(new BigDecimal("8.5")), DisplayFormats.parseNumber("8.5"));
        assertEquals(Optional.of(new BigDecimal("4.5")), DisplayFormats.parseNumber("4.5 (3.0 + 1.5)"));
        assertEquals(Optional.empty(), DisplayFormats.parseNumber(DisplayConfig.NOT_APPLICABLE));
        assertEquals(Optional.empty(), DisplayFormats.parseNumber(""));
    }
}
