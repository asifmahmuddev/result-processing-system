package com.result.service;

import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.Enrollment;
import com.result.model.LetterGrade;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Semester;
import com.result.model.Student;
import com.result.model.Term;
import com.result.support.TestApplication;
import com.result.support.TestData;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.result.support.ValidationAssertions.assertRejected;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CourseServiceTest {

    private static final MarkItem QUIZ_1 = MarkItem.quiz(1);
    private static final MarkItem FINAL = MarkItem.of(MarkComponent.FINAL);
    private static final MarkItem LAB = MarkItem.of(MarkComponent.LAB);
    private static final MarkItem EXTRA = MarkItem.of(MarkComponent.EXTRA);
    private static final MarkSchemeInput STANDARD = MarkSchemeInput.of(MarkScheme.standard(TestData.THEORY_ONLY));

    private TestApplication application;
    private CourseService courseService;
    private Account teacher;
    private Course mat101;

    @Before
    public void addCourse() throws Exception {
        application = new TestApplication();
        courseService = application.courseService;
        teacher = application.createTeacher("rhale", "Ruth Hale");
        mat101 = application.addCourse(teacher, "MAT101", 1, Term.SPRING, 2020);
    }

    @After
    public void closeApplication() {
        application.close();
    }

    private void enrollTom() throws Exception {
        courseService.enrollStudent(teacher, mat101.getId(), "100001", "Tom Hart");
    }

    @Test
    public void aCourseCopiesTheCodeTitleAndCreditFromTheCatalog() throws Exception {
        Course course = courseService.addCourse(
            teacher, application.catalogCourse("CSE103"), " 2 ", Term.FALL, "2019", MarkSchemeInput.of(MarkScheme.standard(TestData.THEORY_AND_LAB))
        );

        assertEquals("CSE103", course.getCode());
        assertEquals("Structured Programming", course.getTitle());
        assertEquals(new BigDecimal("4.5"), course.getCredit());
        assertEquals(2, course.getSection());
        assertEquals(new Semester(Term.FALL, 2019), course.getSemester());
        assertEquals(new BigDecimal("3.0"), course.getCredits().getTheory());
        assertEquals(new BigDecimal("1.5"), course.getCredits().getLab());
        assertTrue(course.getId() > 0);
        assertEquals(2, courseService.getCourses(teacher).size());
    }

    @Test
    public void coursesAreListedNewestFirst() throws Exception {
        Course olderCourse = application.addCourse(teacher, "ENG101", 1, Term.FALL, 2019);
        Course newerCourse = application.addCourse(teacher, "PHY209", 1, Term.SUMMER, 2020);

        List<Course> courses = courseService.getCourses(teacher);

        assertEquals(newerCourse.getId(), courses.get(0).getId());
        assertEquals(mat101.getId(), courses.get(1).getId());
        assertEquals(olderCourse.getId(), courses.get(2).getId());
    }

    @Test
    public void aSectionCanExistOnlyOnceInASemester() {
        assertRejected("MAT101 section 1, Spring 2020 already exists.", () -> application.addCourse(teacher, "MAT101", 1, Term.SPRING, 2020));
    }

    @Test
    public void invalidCourseDetailsAreRejected() {
        assertRejected("Choose a course from the catalog.", () -> courseService.addCourse(teacher, null, "1", Term.SPRING, "2020", STANDARD));
        assertRejected("Choose a term.", () -> courseService.addCourse(teacher, application.catalogCourse("ENG101"), "1", null, "2020", STANDARD));
        assertRejected(
            "Section must be from 1 to 99.", () -> courseService.addCourse(teacher, application.catalogCourse("ENG101"), "0", Term.SPRING, "2020", STANDARD)
        );
    }

    @Test
    public void onlyTeachersAddCourses() {
        assertRejected("Only teachers can have courses.", () -> courseService.addCourse(
            application.admin, application.catalogCourse("ENG101"), "1", Term.SPRING, "2020", STANDARD
        ));
    }

    @Test
    public void aCourseRemovedFromTheCatalogCannotBeAdded() throws Exception {
        application.catalogService.removeCourse(application.admin, "ENG102");

        assertRejected("ENG102 is no longer in the catalog.", () -> courseService.addCourse(
            teacher, new CatalogCourse("ENG102", "Composition and Communication Skills", TestData.THEORY_ONLY), "1", Term.SPRING, "2020", STANDARD
        ));
    }

    @Test
    public void aLabCourseNeedsALabMaximumAndOtherCoursesIgnoreIt() throws Exception {
        assertRejected("Lab maximum must be from 1 to 100.", () -> courseService.addCourse(
            teacher, application.catalogCourse("CSE207"), "1", Term.SPRING, "2020", STANDARD
        ));

        Course noLab = courseService.addCourse(
            teacher, application.catalogCourse("ENG101"), "1", Term.SPRING, "2020", new MarkSchemeInput("3", "2", "10", "20", "20", "50", "25", "0")
        );

        assertEquals(0, noLab.getMarkScheme().getMaximum(MarkComponent.LAB));
    }

    @Test
    public void aLabOnlyCourseIsMarkedByItsLabAlone() throws Exception {
        Course drawing = courseService.addCourse(
            teacher, application.catalogCourse("CSE200"), "1", Term.SPRING, "2020", new MarkSchemeInput("0", "", "", "20", "20", "50", "100", "0")
        );
        courseService.enrollStudent(teacher, drawing.getId(), "100001", "Tom Hart");

        assertEquals(100, drawing.getMarkScheme().getMaximum(MarkComponent.LAB));
        assertFalse(drawing.getMarkScheme().hasQuizzes());
        assertRejected("Final is not part of this course's marks.", () -> courseService.updateMark(teacher, drawing.getId(), "100001", FINAL, "40"));
        courseService.updateMark(teacher, drawing.getId(), "100001", LAB, "88");
        assertEquals(Optional.of(LetterGrade.A_MINUS), application.resultService.getGradeSheet(drawing).get(0).getGrade());
    }

    @Test
    public void aLabOnlyCourseCanHaveQuizzes() throws Exception {
        Course drawing = courseService.addCourse(
            teacher, application.catalogCourse("CSE200"), "1", Term.SPRING, "2020", new MarkSchemeInput("2", "2", "20", "0", "0", "0", "80", "0")
        );
        courseService.enrollStudent(teacher, drawing.getId(), "100001", "Tom Hart");
        courseService.updateMark(teacher, drawing.getId(), "100001", QUIZ_1, "16");
        courseService.updateMark(teacher, drawing.getId(), "100001", MarkItem.quiz(2), "18");
        courseService.updateMark(teacher, drawing.getId(), "100001", LAB, "70");

        assertEquals(Optional.of(new BigDecimal("17.00")), application.resultService.getGradeSheet(drawing).get(0).getQuizMark());
        assertEquals(0, new BigDecimal("87").compareTo(application.resultService.getGradeSheet(drawing).get(0).getTotal().get()));
    }

    @Test
    public void theSchemeMaximumsMustAddUpToOneHundred() {
        assertRejected("The maximums of the quiz mark, mid terms, final, and lab add up to 110; they must add up to 100.", () -> courseService.addCourse(
            teacher, application.catalogCourse("ENG101"), "1", Term.SPRING, "2020", new MarkSchemeInput("3", "2", "20", "20", "20", "50", "0", "0")
        ));
    }

    @Test
    public void keepingTheCodeKeepsTheCoursesOwnTitleAndCredit() throws Exception {
        application.catalogService.updateCourse(application.admin, "MAT101", "Calculus", TestApplication.creditsInput(TestData.credits("3.0", "0.5")));

        Course changed = courseService.updateCourse(
            teacher, mat101.getId(), application.catalogCourse("MAT101"), "3", Term.SUMMER, "2020",
            new MarkSchemeInput("2", "2", "10", "30", "0", "60", "0", "5")
        );

        assertEquals("Differential & Integral Calculus", changed.getTitle());
        assertEquals(new BigDecimal("3.0"), changed.getCredit());
        assertEquals(3, changed.getSection());
        assertEquals(2, changed.getMarkScheme().getQuizCount());
        assertEquals(5, courseService.getCourses(teacher).get(0).getMarkScheme().getMaximum(MarkComponent.EXTRA));
    }

    @Test
    public void choosingAnotherCatalogCourseCopiesItsDetails() throws Exception {
        Course changed = courseService.updateCourse(
            teacher, mat101.getId(), application.catalogCourse("CSE209"), "1", Term.SPRING, "2020",
            MarkSchemeInput.of(MarkScheme.standard(TestData.THEORY_AND_LAB))
        );

        assertEquals("CSE209", changed.getCode());
        assertEquals("Electrical Circuits", changed.getTitle());
        assertEquals(new BigDecimal("4.0"), changed.getCredit());
    }

    @Test
    public void aChangeMayNotPutAStudentInTwoSectionsOfOneCourse() throws Exception {
        Course eng101 = application.addCourse(teacher, "ENG101", 1, Term.SPRING, 2020);
        enrollTom();
        courseService.enrollStudent(teacher, eng101.getId(), "100001", "");

        assertRejected("Student 100001 already takes MAT101 in another section in Spring 2020.", () -> courseService.updateCourse(
            teacher, eng101.getId(), application.catalogCourse("MAT101"), "2", Term.SPRING, "2020", STANDARD
        ));
    }

    @Test
    public void aSchemeChangeMustKeepEveryEnteredMark() throws Exception {
        enrollTom();
        courseService.updateMark(teacher, mat101.getId(), "100001", MarkItem.quiz(3), "7");
        courseService.updateMark(teacher, mat101.getId(), "100001", FINAL, "45");

        assertRejected("Quiz III has marks for 1 student(s). Clear them before removing Quiz III from the scheme.", () -> courseService.updateCourse(
            teacher, mat101.getId(), application.catalogCourse("MAT101"), "1", Term.SPRING, "2020",
            new MarkSchemeInput("2", "1", "10", "20", "20", "50", "0", "0")
        ));
        assertRejected("Tom Hart (100001) has 45 in Final, which is more than the new maximum of 40.", () -> courseService.updateCourse(
            teacher, mat101.getId(), application.catalogCourse("MAT101"), "1", Term.SPRING, "2020",
            new MarkSchemeInput("3", "2", "20", "20", "20", "40", "0", "0")
        ));
    }

    @Test
    public void deletingACourseDeletesItsMarksAndUnusedStudents() throws Exception {
        enrollTom();
        courseService.updateMark(teacher, mat101.getId(), "100001", QUIZ_1, "8");

        courseService.deleteCourse(teacher, mat101.getId());

        assertTrue(courseService.getCourses(teacher).isEmpty());
        assertFalse(application.resultService.findTranscript("100001").isPresent());
    }

    @Test
    public void aNewStudentNeedsAName() {
        assertRejected(
            "Student 100001 is new, so the student name is required.", () -> courseService.enrollStudent(teacher, mat101.getId(), "100001", " ")
        );
    }

    @Test
    public void aKnownStudentCanBeAddedByIdAlone() throws Exception {
        Course eng101 = application.addCourse(teacher, "ENG101", 1, Term.SPRING, 2020);
        enrollTom();

        Student student = courseService.enrollStudent(teacher, eng101.getId(), "100001", "");

        assertEquals("Tom Hart", student.getName());
    }

    @Test
    public void aKnownStudentIdCannotTakeADifferentName() throws Exception {
        Course eng101 = application.addCourse(teacher, "ENG101", 1, Term.SPRING, 2020);
        enrollTom();

        assertRejected("Student ID 100001 belongs to Tom Hart. Leave the name blank or enter that name.", () -> courseService.enrollStudent(
            teacher, eng101.getId(), "100001", "Amy Webb"
        ));
    }

    @Test
    public void aStudentCanBeInACourseOnlyOnce() throws Exception {
        enrollTom();

        assertRejected("Tom Hart (100001) is already in this course.", () -> courseService.enrollStudent(teacher, mat101.getId(), "100001", ""));
    }

    @Test
    public void aStudentCannotTakeTwoSectionsOfACourseInOneSemester() throws Exception {
        Course secondSection = application.addCourse(teacher, "MAT101", 2, Term.SPRING, 2020);
        enrollTom();

        assertRejected(
            "Tom Hart (100001) already takes MAT101 section 1, Spring 2020.", () -> courseService.enrollStudent(teacher, secondSection.getId(), "100001", "")
        );
    }

    @Test
    public void marksAreSavedAndBlankInputClearsThem() throws Exception {
        enrollTom();

        Enrollment saved = courseService.updateMark(teacher, mat101.getId(), "100001", QUIZ_1, "8.5");
        assertEquals(Optional.of(new BigDecimal("8.50")), saved.getMarks().getMark(QUIZ_1));

        Enrollment cleared = courseService.updateMark(teacher, mat101.getId(), "100001", QUIZ_1, "");
        assertEquals(Optional.empty(), cleared.getMarks().getMark(QUIZ_1));
    }

    @Test
    public void aMarkCannotBeAboveItsMaximum() throws Exception {
        enrollTom();

        assertRejected("Quiz I must be from 0 to 10.", () -> courseService.updateMark(teacher, mat101.getId(), "100001", QUIZ_1, "10.5"));
        assertRejected("Final must be from 0 to 50.", () -> courseService.updateMark(teacher, mat101.getId(), "100001", FINAL, "51"));
    }

    @Test
    public void onlyTheSchemesItemsCanBeMarked() throws Exception {
        enrollTom();

        assertRejected("Lab is not part of this course's marks.", () -> courseService.updateMark(teacher, mat101.getId(), "100001", LAB, "5"));
        assertRejected(
            "Quiz IV is not part of this course's marks.", () -> courseService.updateMark(teacher, mat101.getId(), "100001", MarkItem.quiz(4), "5")
        );
        assertRejected("Extra is not part of this course's marks.", () -> courseService.updateMark(teacher, mat101.getId(), "100001", EXTRA, "1"));
    }

    @Test
    public void completeMarksGiveATotalAndGrade() throws Exception {
        enrollTom();
        application.enterTotal(teacher, mat101, "100001", "84.5");

        assertEquals(0, new BigDecimal("84.5").compareTo(application.resultService.getGradeSheet(mat101).get(0).getTotal().get()));
        assertEquals(Optional.of(LetterGrade.B_PLUS), application.resultService.getGradeSheet(mat101).get(0).getGrade());
    }

    @Test
    public void onlyIncompleteWithdrawnSatisfactoryUnsatisfactoryOrPassCanBeGiven() throws Exception {
        enrollTom();

        Enrollment withdrawn = courseService.setSpecialGrade(teacher, mat101.getId(), "100001", LetterGrade.W);
        assertEquals(Optional.of(LetterGrade.W), withdrawn.getSpecialGrade());

        assertRejected("Only I, W, S, U, or P can be given in place of the calculated grade.", () -> courseService.setSpecialGrade(
            teacher, mat101.getId(), "100001", LetterGrade.A
        ));
    }

    @Test
    public void teachersCanChangeOnlyTheirOwnCourses() throws Exception {
        Account otherTeacher = application.createTeacher("pkerr", "Paul Kerr");

        assertRejected("Only the teacher of MAT101 section 1, Spring 2020 can change it.", () -> courseService.deleteCourse(otherTeacher, mat101.getId()));
    }

    @Test
    public void removingAStudentFromTheLastCourseDeletesTheStudent() throws Exception {
        enrollTom();

        courseService.removeStudent(teacher, mat101.getId(), "100001");

        assertFalse(application.resultService.findTranscript("100001").isPresent());
    }

    @Test
    public void aRenamedStudentKeepsTheNewNameEverywhere() throws Exception {
        courseService.enrollStudent(teacher, mat101.getId(), "100001", "Tom Hrat");

        courseService.renameStudent(teacher, mat101.getId(), "100001", "Tom Hart");

        assertEquals("Tom Hart", application.resultService.findTranscript("100001").get().getStudent().getName());
    }

    @Test
    public void studentCountsAreKeptPerCourse() throws Exception {
        enrollTom();
        courseService.enrollStudent(teacher, mat101.getId(), "100002", "Amy Webb");

        assertEquals(Integer.valueOf(2), courseService.getStudentCountsByCourse().get(mat101.getId()));
    }
}
