package com.result.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class MarkItemTest {

    @Test
    public void quizzesAreLabelledWithRomanNumerals() {
        assertEquals("Quiz I", MarkItem.quiz(1).getLabel());
        assertEquals("Quiz IV", MarkItem.quiz(4).getLabel());
        assertEquals("Quiz IX", MarkItem.quiz(9).getLabel());
        assertEquals("Quiz X", MarkItem.quiz(10).getLabel());
        assertEquals("III", MarkItem.quiz(3).getShortLabel());
    }

    @Test
    public void otherPartsUseTheirOwnLabel() {
        assertEquals("Mid Term II", MarkItem.of(MarkComponent.MID_TERM_2).getLabel());
        assertEquals("Lab", MarkItem.of(MarkComponent.LAB).getShortLabel());
        assertFalse(MarkItem.of(MarkComponent.FINAL).isQuiz());
        assertEquals(0, MarkItem.of(MarkComponent.FINAL).getQuizNumber());
    }

    @Test
    public void itemsAreEqualByPartAndQuizNumber() {
        assertEquals(MarkItem.quiz(2), MarkItem.quiz(2));
        assertEquals(MarkItem.quiz(2).hashCode(), MarkItem.quiz(2).hashCode());
        assertNotEquals(MarkItem.quiz(2), MarkItem.quiz(3));
        assertEquals(MarkItem.of(MarkComponent.LAB), MarkItem.of(MarkComponent.LAB));
        assertTrue(MarkItem.quiz(1).isQuiz());
    }

    @Test(expected = IllegalArgumentException.class)
    public void quizzesAreNumberedFromOne() {
        MarkItem.quiz(0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void aQuizNeedsANumber() {
        MarkItem.of(MarkComponent.QUIZ);
    }
}
