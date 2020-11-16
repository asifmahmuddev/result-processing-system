package com.result.service;

import com.result.model.Account;
import com.result.model.Course;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.Student;
import com.result.model.Term;
import com.result.model.Transcript;
import com.result.support.TestApplication;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ResultServiceTest {

    private TestApplication application;
    private ResultService resultService;
    private Account ruth;
    private Account paul;

    @Before
    public void createTeachers() throws Exception {
        application = new TestApplication();
        resultService = application.resultService;
        ruth = application.createTeacher("rhale", "Ruth Hale");
        paul = application.createTeacher("pkerr", "Paul Kerr");
    }

    @After
    public void closeApplication() {
        application.close();
    }

    private void enroll(Account teacher, Course course, String studentId, String name) throws Exception {
        application.courseService.enrollStudent(teacher, course.getId(), studentId, name);
    }

    @Test
    public void gradeSheetsShowEachStudentsCgpaAcrossAllTeachers() throws Exception {
        Course mat101 = application.addCourse(ruth, "MAT101", 1, Term.SPRING, 2020);
        Course cse103 = application.addCourse(paul, "CSE103", 1, Term.SPRING, 2020);
        enroll(ruth, mat101, "100001", "Tom Hart");
        enroll(paul, cse103, "100001", "");
        application.enterTotal(ruth, mat101, "100001", "92");
        application.enterTotal(paul, cse103, "100001", "50");

        GradeSheetEntry entry = resultService.getGradeSheet(mat101).get(0);

        assertEquals(Optional.of(LetterGrade.A), entry.getGrade());
        assertEquals(Optional.of(new BigDecimal("1.60")), entry.getCgpa());
        assertEquals(Optional.of(LetterGrade.F), resultService.getGradeSheet(cse103).get(0).getGrade());
    }

    @Test
    public void anEarlierAttemptShowsRetakenOnItsGradeSheet() throws Exception {
        Course firstAttempt = application.addCourse(ruth, "MAT101", 1, Term.FALL, 2019);
        Course secondAttempt = application.addCourse(paul, "MAT101", 2, Term.SPRING, 2020);
        enroll(ruth, firstAttempt, "100001", "Tom Hart");
        enroll(paul, secondAttempt, "100001", "");
        application.enterTotal(ruth, firstAttempt, "100001", "40");
        application.enterTotal(paul, secondAttempt, "100001", "88");

        assertEquals(Optional.of(LetterGrade.R), resultService.getGradeSheet(firstAttempt).get(0).getGrade());
        assertEquals(Optional.of(LetterGrade.A_MINUS), resultService.getGradeSheet(secondAttempt).get(0).getGrade());
        assertEquals(Optional.of(new BigDecimal("3.70")), resultService.getGradeSheet(firstAttempt).get(0).getCgpa());
    }

    @Test
    public void gradeSheetsListStudentsByStudentId() throws Exception {
        Course mat101 = application.addCourse(ruth, "MAT101", 1, Term.SPRING, 2020);
        enroll(ruth, mat101, "100002", "Amy Webb");
        enroll(ruth, mat101, "100001", "Tom Hart");

        List<GradeSheetEntry> gradeSheet = resultService.getGradeSheet(mat101);

        assertEquals("100001", gradeSheet.get(0).getStudentId());
        assertEquals("100002", gradeSheet.get(1).getStudentId());
        assertFalse(gradeSheet.get(0).getGrade().isPresent());
        assertFalse(gradeSheet.get(0).getCgpa().isPresent());
        assertFalse(gradeSheet.get(0).getTotal().isPresent());
    }

    @Test
    public void transcriptsListEveryCourseInSemesterOrder() throws Exception {
        Course laterCourse = application.addCourse(ruth, "ENG101", 1, Term.SPRING, 2020);
        Course earlierCourse = application.addCourse(paul, "MAT101", 1, Term.FALL, 2019);
        enroll(ruth, laterCourse, "100001", "Tom Hart");
        enroll(paul, earlierCourse, "100001", "");
        application.enterTotal(ruth, laterCourse, "100001", "81");
        application.enterTotal(paul, earlierCourse, "100001", "97");

        Transcript transcript = resultService.findTranscript("100001").get();

        assertEquals("Tom Hart", transcript.getStudent().getName());
        assertEquals("MAT101", transcript.getResults().get(0).getCourse().getCode());
        assertEquals("ENG101", transcript.getResults().get(1).getCourse().getCode());
        assertEquals(0, new BigDecimal("97").compareTo(transcript.getResults().get(0).getTotal().get()));
        assertEquals(Optional.of(new BigDecimal("3.50")), transcript.getSummary().getCgpa());
        assertEquals(0, new BigDecimal("6").compareTo(transcript.getSummary().getEarnedCredits()));
    }

    @Test
    public void unknownStudentsHaveNoTranscript() {
        assertFalse(resultService.findTranscript("999999").isPresent());
    }

    @Test
    public void studentsAreFoundByPartOfTheirIdOrNameIgnoringCase() throws Exception {
        Course mat101 = application.addCourse(ruth, "MAT101", 1, Term.SPRING, 2020);
        enroll(ruth, mat101, "100002", "Amy Webb");
        enroll(ruth, mat101, "200003", "Tim Holt");
        enroll(ruth, mat101, "100001", "Tom Hart");

        assertEquals(Arrays.asList("100001", "100002", "200003"), studentIds(resultService.findStudents("  ")));
        assertEquals(Arrays.asList("100001", "200003"), studentIds(resultService.findStudents("T")));
        assertEquals(Arrays.asList("100002"), studentIds(resultService.findStudents(" webb ")));
        assertEquals(Arrays.asList("200003"), studentIds(resultService.findStudents("2000")));
        assertTrue(resultService.findStudents("Zed").isEmpty());
    }

    private static List<String> studentIds(List<Student> students) {
        return students.stream().map(Student::getStudentId).collect(Collectors.toList());
    }
}
