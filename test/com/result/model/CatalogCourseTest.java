package com.result.model;

import org.junit.Test;

import java.math.BigDecimal;

import static com.result.support.TestData.credits;
import static org.junit.Assert.assertEquals;

public class CatalogCourseTest {

    @Test
    public void aCatalogCourseHasTheCreditOfItsParts() {
        CatalogCourse databaseSystems = new CatalogCourse("CSE302", "Database Systems", credits("3.0", "1.5"));

        assertEquals(new BigDecimal("4.5"), databaseSystems.getCredit());
        assertEquals(new BigDecimal("1.5"), databaseSystems.getCredits().getLab());
    }

    @Test
    public void aCatalogCourseShowsItsCodeAndTitle() {
        assertEquals("CSE360 - Computer Architecture", new CatalogCourse("CSE360", "Computer Architecture", credits("3.0", "0.0")).toString());
    }
}
