package com.result.model;

import org.junit.Test;

import java.math.BigDecimal;

import static com.result.support.TestData.credits;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CourseCreditsTest {

    @Test
    public void theCreditIsTheTheoryAndLabAddedTogether() {
        CourseCredits both = credits("3.0", "1.5");

        assertEquals(new BigDecimal("4.5"), both.getTotal());
        assertTrue(both.hasTheory());
        assertTrue(both.hasLab());
    }

    @Test
    public void aCourseCanHaveOnlyTheoryOrOnlyALab() {
        CourseCredits theoryOnly = credits("3.0", "0.0");
        CourseCredits labOnly = credits("0.0", "1.0");

        assertFalse(theoryOnly.hasLab());
        assertEquals(new BigDecimal("0.0"), theoryOnly.getLab());
        assertFalse(labOnly.hasTheory());
        assertEquals(new BigDecimal("1.0"), labOnly.getTotal());
    }

    @Test(expected = IllegalArgumentException.class)
    public void aCourseNeedsTheoryOrALab() {
        credits("0.0", "0.0");
    }

    @Test(expected = IllegalArgumentException.class)
    public void creditsCannotBeNegative() {
        credits("3.0", "-1.0");
    }
}
