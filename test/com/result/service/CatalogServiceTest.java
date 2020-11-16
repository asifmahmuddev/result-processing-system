package com.result.service;

import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.Term;
import com.result.repository.Database;
import com.result.support.TestApplication;
import com.result.support.TestData;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import static com.result.support.ValidationAssertions.assertRejected;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CatalogServiceTest {

    private TestApplication application;
    private CatalogService catalogService;
    private Account admin;

    @Before
    public void openApplication() throws Exception {
        application = new TestApplication();
        catalogService = application.catalogService;
        admin = application.admin;
    }

    @After
    public void closeApplication() {
        application.close();
    }

    private List<String> codes() {
        return catalogService.getCourses().stream().map(CatalogCourse::getCode).collect(Collectors.toList());
    }

    @Test
    public void aNewDatabaseStartsWithAnEmptyCatalog() {
        try (Database database = Database.inMemory()) {
            assertTrue(ApplicationServices.create(database).getCatalogService().getCourses().isEmpty());
        }
    }

    @Test
    public void theCatalogIsListedInCodeOrder() {
        List<String> codes = codes();

        assertEquals(TestData.CATALOG.size(), codes.size());
        assertEquals("CSE103", codes.get(0));
        assertEquals("PHY209", codes.get(codes.size() - 1));
    }

    @Test
    public void theAdminAddsCoursesWithTheoryALabOrBoth() throws Exception {
        CatalogCourse databaseSystems = catalogService.addCourse(admin, " cse302 ", "Database Systems", new CourseCreditsInput(true, "3", true, "1.5"));
        CatalogCourse architecture = catalogService.addCourse(admin, "CSE360", "Computer Architecture", new CourseCreditsInput(true, "3", false, "2"));
        CatalogCourse drawing = catalogService.addCourse(admin, "CSE201", "Workshop Practice", new CourseCreditsInput(false, "", true, "1"));

        assertEquals("CSE302", databaseSystems.getCode());
        assertEquals(new BigDecimal("4.5"), databaseSystems.getCredit());
        assertEquals(new BigDecimal("0.0"), architecture.getCredits().getLab());
        assertFalse(drawing.getCredits().hasTheory());
        assertEquals(new BigDecimal("1.5"), application.catalogCourse("CSE302").getCredits().getLab());
    }

    @Test
    public void theAdminUpdatesAndRemovesCatalogCourses() throws Exception {
        catalogService.addCourse(admin, "CSE225", "Digital Logic Design", new CourseCreditsInput(true, "3", true, "1"));

        CatalogCourse updated = catalogService.updateCourse(admin, "cse225", "Digital Logic", new CourseCreditsInput(true, "3", false, ""));
        assertEquals("Digital Logic", application.catalogCourse("CSE225").getTitle());
        assertFalse(updated.getCredits().hasLab());

        catalogService.removeCourse(admin, "CSE225");
        assertFalse(codes().contains("CSE225"));
    }

    @Test
    public void catalogChangesAreCheckedAndLimitedToTheAdmin() throws Exception {
        Account ruth = application.createTeacher("rhale", "Ruth Hale");
        CourseCreditsInput theory = new CourseCreditsInput(true, "3", false, "");

        assertRejected("Only the admin can change the course catalog.", () -> catalogService.addCourse(ruth, "CSE225", "Digital Logic", theory));
        assertRejected("ENG101 is already in the catalog.", () -> catalogService.addCourse(admin, "eng101", "English Again", theory));
        assertRejected("XYZ999 is not in the catalog.", () -> catalogService.updateCourse(admin, "XYZ999", "Nothing", theory));
        assertRejected("XYZ999 is not in the catalog.", () -> catalogService.removeCourse(admin, "XYZ999"));
        assertRejected(
            "Choose theory, lab, or both.", () -> catalogService.addCourse(admin, "CSE225", "Digital Logic", new CourseCreditsInput(false, "3", false, "1"))
        );
    }

    @Test
    public void aCourseKeepsTheTitleAndCreditsItWasAddedWith() throws Exception {
        Account ruth = application.createTeacher("rhale", "Ruth Hale");
        Course course = application.addCourse(ruth, "CSE207", 1, Term.SPRING, 2020);

        catalogService.updateCourse(admin, "CSE207", "Data Structures and Algorithms", new CourseCreditsInput(true, "3", true, "1.5"));
        catalogService.removeCourse(admin, "CSE207");

        Course stored = application.courseService.getCourses(ruth).get(0);
        assertEquals(course.getId(), stored.getId());
        assertEquals("Data Structures", stored.getTitle());
        assertEquals(new BigDecimal("4.0"), stored.getCredit());
        assertEquals(new BigDecimal("1.0"), stored.getCredits().getLab());
    }
}
