package com.result.model;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class SemesterTest {

    @Test
    public void semestersSortInCalendarOrder() {
        Semester summer2019 = new Semester(Term.SUMMER, 2019);
        Semester fall2019 = new Semester(Term.FALL, 2019);
        Semester spring2020 = new Semester(Term.SPRING, 2020);
        Semester summer2020 = new Semester(Term.SUMMER, 2020);
        List<Semester> semesters = Arrays.asList(summer2020, spring2020, summer2019, fall2019);

        Collections.sort(semesters);

        assertEquals(Arrays.asList(summer2019, fall2019, spring2020, summer2020), semesters);
        assertTrue(summer2020.isAfter(spring2020));
        assertTrue(spring2020.isAfter(fall2019));
        assertFalse(fall2019.isAfter(spring2020));
        assertFalse(spring2020.isAfter(spring2020));
    }

    @Test
    public void semestersWithTheSameTermAndYearAreEqual() {
        assertEquals(new Semester(Term.SPRING, 2020), new Semester(Term.SPRING, 2020));
        assertEquals(new Semester(Term.SPRING, 2020).hashCode(), new Semester(Term.SPRING, 2020).hashCode());
        assertNotEquals(new Semester(Term.SPRING, 2020), new Semester(Term.FALL, 2019));
    }

    @Test
    public void semestersReadAsTermAndYear() {
        assertEquals("Summer 2020", new Semester(Term.SUMMER, 2020).toString());
    }
}
