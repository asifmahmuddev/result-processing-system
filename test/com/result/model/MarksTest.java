package com.result.model;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MarksTest {

    private static final MarkItem QUIZ_1 = MarkItem.quiz(1);
    private static final MarkItem FINAL = MarkItem.of(MarkComponent.FINAL);

    @Test
    public void aMarkCanBeSetAndRead() {
        Marks marks = Marks.NONE.withMark(QUIZ_1, new BigDecimal("8.5")).withMark(FINAL, new BigDecimal("40"));

        assertEquals(Optional.of(new BigDecimal("8.5")), marks.getMark(QUIZ_1));
        assertEquals(Optional.of(new BigDecimal("40")), marks.getMark(FINAL));
        assertEquals(Optional.empty(), marks.getMark(MarkItem.quiz(2)));
        assertEquals(2, marks.getMarkedItems().size());
    }

    @Test
    public void aNullMarkClearsTheItem() {
        Marks marks = Marks.NONE.withMark(FINAL, new BigDecimal("40")).withMark(FINAL, null);

        assertEquals(Optional.empty(), marks.getMark(FINAL));
        assertTrue(marks.getMarkedItems().isEmpty());
    }

    @Test
    public void settingAMarkLeavesTheOriginalUnchanged() {
        Marks original = Marks.NONE.withMark(FINAL, new BigDecimal("40"));
        Marks changed = original.withMark(FINAL, new BigDecimal("45"));

        assertEquals(Optional.of(new BigDecimal("40")), original.getMark(FINAL));
        assertEquals(Optional.of(new BigDecimal("45")), changed.getMark(FINAL));
        assertFalse(changed.getMarkedItems().isEmpty());
    }

    @Test
    public void noMarksAreEmpty() {
        assertTrue(Marks.NONE.getMarkedItems().isEmpty());
    }
}
