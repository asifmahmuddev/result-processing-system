package com.result;

import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.CourseResult;
import com.result.model.Gender;
import com.result.model.GradeSheetEntry;
import com.result.model.LetterGrade;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Position;
import com.result.model.SecurityQuestion;
import com.result.model.Semester;
import com.result.model.Term;
import com.result.model.Transcript;
import com.result.repository.Database;
import com.result.service.AccountService;
import com.result.service.ApplicationServices;
import com.result.service.ResultService;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Checks that the sample database matches the README and covers every case the application handles.
 */
public class SampleDataTest {

    private static final Path SAMPLE_DATABASE = Paths.get("data", "results-sample.db");
    private static final Semester LATEST_SEMESTER = new Semester(Term.SUMMER, 2020);
    private static final int FIRST_STUDENT_ID = 100001;
    private static final int STUDENT_COUNT = 14;
    private static final MarkItem EXTRA = MarkItem.of(MarkComponent.EXTRA);

    // User ID, password, and security answer of the admin and of each sample teacher.
    private static final String[][] ACCOUNTS = {
        {"admin", "admin123", "Bath"},
        {"rhale", "rhale123", "York"},
        {"pkerr", "pkerr123", "Hillside"},
        {"apratt", "apratt123", "Annie"},
        {"mdunn", "mdunn123", "Pie"},
        {"jshaw", "jshaw123", "Green"}
    };

    // CGPA of each student from 100001 to 100014, as listed in the README; null where no result counts in the CGPA.
    private static final String[] CGPAS = {"3.88", "4.00", "2.75", "3.37", "0.98", "2.37", "3.13", "2.69", "2.24", "2.20", "1.70", "1.45", null, null};

    private static final Set<String> CATALOG_CODES = new HashSet<>(
        Arrays.asList(
            "ENG101", "ENG102", "CHE109", "PHY109", "PHY209", "MAT101", "MAT102", "STA102",
            "CSE103", "CSE110", "CSE207", "CSE209", "CSE326", "CSE200", "CSE302", "CSE360"
        )
    );

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private Database database;
    private AccountService accountService;
    private ApplicationServices services;
    private ResultService resultService;

    @Before
    public void openCopyOfSampleDatabase() throws Exception {
        Path copy = temporaryFolder.getRoot().toPath().resolve("results.db");
        Files.copy(SAMPLE_DATABASE, copy);
        database = Database.open(copy);
        services = ApplicationServices.create(database);
        accountService = services.getAccountService();
        resultService = services.getResultService();
    }

    @After
    public void closeDatabase() {
        database.close();
    }

    private List<Account> logInEveryone() {
        return Arrays.stream(ACCOUNTS).map(account -> accountService.logIn(account[0], account[1]).get()).collect(Collectors.toList());
    }

    private List<Course> findEveryCourse() {
        List<Course> courses = new ArrayList<>();
        logInEveryone().stream().filter(account -> !account.isAdmin()).forEach(teacher -> courses.addAll(services.getCourseService().getCourses(teacher)));
        return courses;
    }

    private List<Transcript> findEveryTranscript() {
        List<Transcript> transcripts = new ArrayList<>();
        for (int studentNumber = 0; studentNumber < STUDENT_COUNT; studentNumber++) {
            transcripts.add(resultService.findTranscript(String.valueOf(FIRST_STUDENT_ID + studentNumber)).get());
        }

        return transcripts;
    }

    @Test
    public void everySampleAccountCanLogInAndRecoverThePassword() throws Exception {
        for (String[] account : ACCOUNTS) {
            Account signedIn = accountService.logIn(account[0], account[1]).get();

            assertEquals(account[0], accountService.verifyRecovery(account[0], signedIn.getSecurityQuestion(), account[2]).getAccountId());
        }

        assertFalse(accountService.needsAdminSetup());
        List<Account> admins = logInEveryone().stream().filter(Account::isAdmin).collect(Collectors.toList());
        assertEquals(1, admins.size());
        assertEquals(Gender.MALE, admins.get(0).getProfile().getGender());
    }

    @Test
    public void accountsCoverEveryPositionGenderQuestionAndContactChoice() {
        Set<Position> positions = EnumSet.noneOf(Position.class);
        Set<Gender> genders = EnumSet.noneOf(Gender.class);
        Set<SecurityQuestion> securityQuestions = EnumSet.noneOf(SecurityQuestion.class);
        Set<String> contactChoices = new HashSet<>();
        for (Account account : logInEveryone()) {
            account.getPosition().ifPresent(positions::add);
            genders.add(account.getProfile().getGender());
            securityQuestions.add(account.getSecurityQuestion());
            contactChoices.add(account.getProfile().getEmail().isPresent() + "/" + account.getProfile().getPhone().isPresent());
            assertTrue(account.getProfile().getDateOfBirth().getYear() < LATEST_SEMESTER.getYear());
        }

        assertEquals(EnumSet.allOf(Position.class), positions);
        assertEquals(EnumSet.allOf(Gender.class), genders);
        assertEquals(EnumSet.allOf(SecurityQuestion.class), securityQuestions);
        assertEquals(new HashSet<>(Arrays.asList("true/true", "true/false", "false/true", "false/false")), contactChoices);
    }

    @Test
    public void theCatalogHasEveryKindOfCourseWithSomeNotOffered() {
        List<CatalogCourse> catalog = services.getCatalogService().getCourses();
        Set<String> catalogCodes = catalog.stream().map(CatalogCourse::getCode).collect(Collectors.toSet());
        Set<String> offeredCodes = findEveryCourse().stream().map(Course::getCode).collect(Collectors.toSet());
        Set<String> notOfferedCodes = catalogCodes.stream().filter(code -> !offeredCodes.contains(code)).collect(Collectors.toSet());
        Set<String> courseKinds = catalog.stream()
            .map(course -> course.getCredits().hasTheory() + "/" + course.getCredits().hasLab())
            .collect(Collectors.toSet());

        assertEquals(CATALOG_CODES, catalogCodes);
        assertEquals(new HashSet<>(Arrays.asList("true/false", "true/true", "false/true")), courseKinds);
        assertTrue(catalogCodes.containsAll(offeredCodes));
        assertEquals(new HashSet<>(Arrays.asList("CSE326", "STA102")), notOfferedCodes);
    }

    @Test
    public void resultsCoverEveryGradeRetakesAndPendingResults() {
        Set<LetterGrade> grades = EnumSet.noneOf(LetterGrade.class);
        boolean hasPendingResult = false;
        for (Transcript transcript : findEveryTranscript()) {
            for (CourseResult result : transcript.getResults()) {
                result.getGrade().ifPresent(grades::add);
                hasPendingResult |= !result.getGrade().isPresent();
            }
        }

        assertEquals(EnumSet.allOf(LetterGrade.class), grades);
        assertTrue(hasPendingResult);
        List<CourseResult> joesResults = resultService.findTranscript("100003").get().getResults();
        assertEquals(2, joesResults.stream().filter(result -> result.getGrade().equals(Optional.of(LetterGrade.R))).count());
        List<CourseResult> lizsResults = resultService.findTranscript("100004").get().getResults();
        assertEquals(Optional.of(LetterGrade.W), lizsResults.get(0).getGrade());
        assertEquals(lizsResults.get(0).getCourse().getCode(), lizsResults.get(3).getCourse().getCode());
    }

    @Test
    public void coursesCoverEveryTermPartAndCreditUpToTheLatestSemester() {
        List<Course> courses = findEveryCourse();
        Set<Term> terms = EnumSet.noneOf(Term.class);
        Set<BigDecimal> credits = new TreeSet<>();
        Set<BigDecimal> labCredits = new TreeSet<>();
        Set<String> courseKinds = new HashSet<>();
        for (Course course : courses) {
            MarkScheme scheme = course.getMarkScheme();
            boolean marksTheory = scheme.getMaximum(MarkComponent.MID_TERM_1) + scheme.getMaximum(MarkComponent.MID_TERM_2)
                + scheme.getMaximum(MarkComponent.FINAL) > 0;
            terms.add(course.getSemester().getTerm());
            credits.add(course.getCredit());
            labCredits.add(course.getCredits().getLab());
            courseKinds.add(course.getCredits().hasTheory() + "/" + course.getCredits().hasLab());
            assertEquals(course.getDisplayName(), course.getCredits().hasTheory(), marksTheory);
            assertEquals(course.getDisplayName(), course.getCredits().hasLab(), scheme.getMaximum(MarkComponent.LAB) > 0);
            assertFalse(course.getDisplayName() + " is after " + LATEST_SEMESTER, course.getSemester().isAfter(LATEST_SEMESTER));
        }

        assertEquals(EnumSet.allOf(Term.class), terms);
        assertEquals(new TreeSet<>(Arrays.asList(new BigDecimal("1.0"), new BigDecimal("3.0"), new BigDecimal("4.0"), new BigDecimal("4.5"))), credits);
        assertEquals(new TreeSet<>(Arrays.asList(new BigDecimal("0.0"), new BigDecimal("1.0"), new BigDecimal("1.5"))), labCredits);
        assertEquals(new HashSet<>(Arrays.asList("true/false", "true/true", "false/true")), courseKinds);
        assertEquals(19, courses.size());
    }

    @Test
    public void markSchemesCoverEveryWayOfCountingQuizzes() {
        List<MarkScheme> schemes = findEveryCourse().stream().map(Course::getMarkScheme).collect(Collectors.toList());

        assertTrue("no quizzes", schemes.stream().anyMatch(scheme -> scheme.getQuizCount() == 0));
        assertTrue("one quiz", schemes.stream().anyMatch(scheme -> scheme.getQuizCount() == 1));
        assertTrue(
            "every quiz averaged", schemes.stream().anyMatch(scheme -> scheme.getQuizCount() > 1 && scheme.getCountedQuizCount() == scheme.getQuizCount())
        );
        assertTrue("best one", schemes.stream().anyMatch(scheme -> scheme.getQuizCount() > 1 && scheme.getCountedQuizCount() == 1));
        assertTrue(
            "best few", schemes.stream().anyMatch(scheme -> scheme.getCountedQuizCount() > 1 && scheme.getCountedQuizCount() < scheme.getQuizCount())
        );
        assertTrue("five or more quizzes", schemes.stream().anyMatch(scheme -> scheme.getQuizCount() >= 5));
        assertEquals(
            new TreeSet<>(Arrays.asList(0, 5, 10, 20)),
            schemes.stream().map(scheme -> scheme.getMaximum(MarkComponent.QUIZ)).collect(Collectors.toCollection(TreeSet::new))
        );
        assertTrue(
            "one mid term", schemes.stream().anyMatch(scheme -> scheme.getMaximum(MarkComponent.MID_TERM_1) > 0
                && scheme.getMaximum(MarkComponent.MID_TERM_2) == 0)
        );
        assertTrue(
            "no mid terms", schemes.stream().anyMatch(scheme -> scheme.getMaximum(MarkComponent.MID_TERM_1) == 0
                && scheme.getMaximum(MarkComponent.MID_TERM_2) == 0)
        );
        assertTrue("extra marks", schemes.stream().anyMatch(scheme -> scheme.getMaximum(MarkComponent.EXTRA) > 0));
        assertTrue("lab only", schemes.stream().anyMatch(scheme -> scheme.getItems().equals(Arrays.asList(MarkItem.of(MarkComponent.LAB)))));
        assertTrue(
            "lab with quizzes", schemes.stream().anyMatch(scheme -> scheme.hasQuizzes() && scheme.getMaximum(MarkComponent.LAB) > 0
                && scheme.getMaximum(MarkComponent.MID_TERM_1) + scheme.getMaximum(MarkComponent.MID_TERM_2) + scheme.getMaximum(MarkComponent.FINAL) == 0)
        );
    }

    @Test
    public void extraMarksCanTakeATotalToTheCapOfOneHundred() {
        Course cse110 = findEveryCourse().stream().filter(course -> course.getCode().equals("CSE110")).findFirst().get();
        GradeSheetEntry amy = resultService.getGradeSheet(cse110).stream().filter(entry -> entry.getStudentId().equals("100002")).findFirst().get();

        assertEquals(Optional.of(new BigDecimal("5.00")), amy.getMarks().getMark(EXTRA));
        assertEquals(0, new BigDecimal("100").compareTo(amy.getTotal().get()));
    }

    @Test
    public void everyGradeSheetAgreesWithTheTranscripts() {
        Map<Long, Integer> studentCounts = services.getCourseService().getStudentCountsByCourse();
        for (Course course : findEveryCourse()) {
            List<GradeSheetEntry> gradeSheet = resultService.getGradeSheet(course);

            assertEquals(course.getDisplayName(), studentCounts.getOrDefault(course.getId(), 0).intValue(), gradeSheet.size());
            for (GradeSheetEntry entry : gradeSheet) {
                Transcript transcript = resultService.findTranscript(entry.getStudentId()).get();
                CourseResult result = transcript.getResults().stream().filter(candidate -> candidate.getCourse().getId() == course.getId()).findFirst().get();
                String row = course.getDisplayName() + ", " + entry.getStudentId();
                assertEquals(row, result.getTotal(), entry.getTotal());
                assertEquals(row, result.getGrade(), entry.getGrade());
                assertEquals(row, transcript.getSummary().getCgpa(), entry.getCgpa());
            }
        }
    }

    @Test
    public void thereIsACourseWithoutStudentsAndATeacherWithoutCourses() {
        Map<Long, Integer> studentCounts = services.getCourseService().getStudentCountsByCourse();
        Account teacherWithoutCourses = accountService.logIn("jshaw", "jshaw123").get();

        assertTrue(findEveryCourse().stream().anyMatch(course -> !studentCounts.containsKey(course.getId())));
        assertTrue(services.getCourseService().getCourses(teacherWithoutCourses).isEmpty());
    }

    @Test
    public void cgpasMatchTheReadme() {
        for (int studentNumber = 0; studentNumber < STUDENT_COUNT; studentNumber++) {
            String studentId = String.valueOf(FIRST_STUDENT_ID + studentNumber);
            Optional<BigDecimal> expected = Optional.ofNullable(CGPAS[studentNumber]).map(BigDecimal::new);

            assertEquals(studentId, expected, resultService.findTranscript(studentId).get().getSummary().getCgpa());
        }
    }
}
