package com.result.model;

import org.junit.Test;

import java.time.Month;

import static org.junit.Assert.assertEquals;

public class TermTest {

    @Test
    public void eachMonthFallsInTheTermThatStartsInOrBeforeIt() {
        assertEquals(Term.SPRING, Term.of(Month.JANUARY));
        assertEquals(Term.SPRING, Term.of(Month.APRIL));
        assertEquals(Term.SUMMER, Term.of(Month.MAY));
        assertEquals(Term.SUMMER, Term.of(Month.AUGUST));
        assertEquals(Term.FALL, Term.of(Month.SEPTEMBER));
        assertEquals(Term.FALL, Term.of(Month.DECEMBER));
    }
}
