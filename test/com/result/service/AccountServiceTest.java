package com.result.service;

import com.result.model.Account;
import com.result.model.Course;
import com.result.model.Gender;
import com.result.model.Position;
import com.result.model.Role;
import com.result.model.SecurityQuestion;
import com.result.model.Term;
import com.result.repository.Database;
import com.result.support.TestApplication;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Optional;

import static com.result.support.TestApplication.PASSWORD;
import static com.result.support.TestApplication.SECURITY_ANSWER;
import static com.result.support.TestApplication.SECURITY_QUESTION;
import static com.result.support.TestApplication.profile;
import static com.result.support.TestData.date;
import static com.result.support.ValidationAssertions.assertRejected;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AccountServiceTest {

    private TestApplication application;
    private AccountService accountService;
    private Account admin;
    private Account ruth;

    @Before
    public void createTeacher() throws Exception {
        application = new TestApplication();
        accountService = application.accountService;
        admin = application.admin;
        ruth = application.createTeacher("rhale", "Ruth Hale");
    }

    @After
    public void closeApplication() {
        application.close();
    }

    @Test
    public void aNewDatabaseNeedsTheAdminSetUpOnce() throws Exception {
        try (Database database = Database.inMemory()) {
            AccountService newAccountService = ApplicationServices.create(database).getAccountService();
            assertTrue(newAccountService.needsAdminSetup());

            Account newAdmin = newAccountService.setUpAdmin(
                " nlane ", profile("Nora Lane", Position.PROFESSOR), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
            );

            assertEquals("nlane", newAdmin.getAccountId());
            assertEquals(Role.ADMIN, newAdmin.getRole());
            assertEquals(Optional.empty(), newAdmin.getPosition());
            assertFalse(newAccountService.needsAdminSetup());
            assertRejected("The admin account has already been set up.", () -> newAccountService.setUpAdmin(
                "second", profile("Sam Lee", null), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
            ));
        }
    }

    @Test
    public void theAdminCreatesTeacherAccounts() throws Exception {
        ProfileInput paulsProfile =
            new ProfileInput("Paul Kerr", "23-09-1975", Gender.MALE, "paul.kerr@example.com", "+1 555-0101", Position.ASSOCIATE_PROFESSOR);
        Account paul = accountService.createTeacher(admin, "pkerr", paulsProfile, PASSWORD, PASSWORD, SecurityQuestion.FAVOURITE_FOOD, "Pie");

        assertEquals(Role.TEACHER, paul.getRole());
        assertEquals(Optional.of(Position.ASSOCIATE_PROFESSOR), paul.getPosition());
        assertEquals(date("23-09-1975"), paul.getProfile().getDateOfBirth());
        assertEquals(Optional.of("paul.kerr@example.com"), paul.getProfile().getEmail());
        List<Account> teachers = accountService.getTeachers(admin);
        assertEquals(2, teachers.size());
        assertEquals("Paul Kerr", teachers.get(0).getName());
        assertEquals("Ruth Hale", teachers.get(1).getName());
    }

    @Test
    public void onlyTheAdminManagesTeacherAccounts() {
        String message = "Only the admin can manage teacher accounts.";
        assertRejected(message, () -> accountService.createTeacher(
            ruth, "pkerr", profile("Paul Kerr", Position.LECTURER), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
        ));
        assertRejected(message, () -> accountService.getTeachers(ruth));
        assertRejected(message, () -> accountService.resetTeacherPassword(ruth, "rhale", "newpass123", "newpass123"));
        assertRejected(message, () -> accountService.deleteTeacher(ruth, "rhale", null));
    }

    @Test
    public void userIdsAreUniqueAcrossTheAdminAndTeachersIgnoringCase() {
        assertRejected("User ID RHALE is already taken.", () -> application.createTeacher("RHALE", "Rita Hale"));
        assertRejected("User ID Admin is already taken.", () -> application.createTeacher("Admin", "Ada Min"));
    }

    @Test
    public void aTeacherNeedsAPositionAndValidDetails() {
        assertRejected("Choose a position.", () -> accountService.createTeacher(
            admin, "pkerr", profile("Paul Kerr", null), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
        ));
        ProfileInput invalidDateProfile = new ProfileInput("Paul Kerr", "30-02-1975", Gender.MALE, "", "", Position.LECTURER);
        assertRejected("Date of birth 30-02-1975 is not a real date.", () -> accountService.createTeacher(
            admin, "pkerr", invalidDateProfile, PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
        ));
        assertRejected("The two passwords do not match.", () -> accountService.createTeacher(
            admin, "pkerr", profile("Paul Kerr", Position.LECTURER), PASSWORD, "secret124", SECURITY_QUESTION, SECURITY_ANSWER
        ));
    }

    @Test
    public void bothTheAdminAndTeachersLogIn() {
        assertEquals("admin", accountService.logIn("ADMIN", PASSWORD).get().getAccountId());
        assertEquals("rhale", accountService.logIn(" rhale ", PASSWORD).get().getAccountId());
        assertFalse(accountService.logIn("rhale", "wrong123").isPresent());
        assertFalse(accountService.logIn("nobody", PASSWORD).isPresent());
        assertFalse(accountService.logIn("", "").isPresent());
    }

    @Test
    public void usersChangeTheirOwnProfileButNotTheirPosition() throws Exception {
        Account changed = accountService.updateProfile(
            ruth, "rhale", new ProfileInput("Ruth Hale-Moss", "12-06-1971", Gender.FEMALE, "ruth@example.com", "", Position.PROFESSOR)
        );

        assertEquals("Ruth Hale-Moss", changed.getName());
        assertEquals(Optional.of("ruth@example.com"), changed.getProfile().getEmail());
        assertEquals(Optional.of(Position.LECTURER), changed.getPosition());
        assertEquals("Ruth Hale-Moss", accountService.logIn("rhale", PASSWORD).get().getName());
    }

    @Test
    public void theAdminChangesATeachersProfileAndPosition() throws Exception {
        Account changed = accountService.updateProfile(admin, "rhale", profile("Ruth Hale", Position.PROFESSOR));

        assertEquals(Optional.of(Position.PROFESSOR), changed.getPosition());
        assertRejected("Choose a position.", () -> accountService.updateProfile(admin, "rhale", profile("Ruth Hale", null)));
        assertEquals("Nora Ann Lane", accountService.updateProfile(admin, "admin", profile("Nora Ann Lane", null)).getName());
    }

    @Test
    public void aTeacherCannotChangeAnotherProfile() throws Exception {
        application.createTeacher("pkerr", "Paul Kerr");

        assertRejected("You can change only your own profile.", () -> accountService.updateProfile(ruth, "pkerr", profile("Paul Kerr", null)));
        assertRejected("You can change only your own profile.", () -> accountService.updateProfile(ruth, "admin", profile("Nora Lane", null)));
    }

    @Test
    public void changingTheOwnPasswordNeedsTheCurrentOne() throws Exception {
        assertRejected("The current password is incorrect.", () -> accountService.changePassword(ruth, "wrong123", "newpass123", "newpass123"));

        accountService.changePassword(ruth, PASSWORD, "newpass123", "newpass123");

        assertFalse(accountService.logIn("rhale", PASSWORD).isPresent());
        assertTrue(accountService.logIn("rhale", "newpass123").isPresent());
    }

    @Test
    public void changingTheOwnSecurityQuestionNeedsTheCurrentPassword() throws Exception {
        assertRejected(
            "The current password is incorrect.", () -> accountService.changeSecurityQuestion(ruth, "wrong123", SecurityQuestion.FIRST_SCHOOL, "Hillside")
        );

        accountService.changeSecurityQuestion(ruth, PASSWORD, SecurityQuestion.FIRST_SCHOOL, "Hillside");

        assertEquals("rhale", accountService.verifyRecovery("rhale", SecurityQuestion.FIRST_SCHOOL, "hillside").getAccountId());
    }

    @Test
    public void theAdminResetsATeachersPasswordAndSecurityQuestion() throws Exception {
        accountService.resetTeacherPassword(admin, "rhale", "fresh1234", "fresh1234");
        accountService.resetTeacherSecurityQuestion(admin, "rhale", SecurityQuestion.FAVOURITE_COLOUR, "Green");

        assertTrue(accountService.logIn("rhale", "fresh1234").isPresent());
        assertEquals("rhale", accountService.verifyRecovery("rhale", SecurityQuestion.FAVOURITE_COLOUR, " GREEN ").getAccountId());
        assertRejected("No teacher has the ID admin.", () -> accountService.resetTeacherPassword(admin, "admin", "fresh1234", "fresh1234"));
    }

    @Test
    public void aTeacherWithoutCoursesIsDeletedStraightAway() throws Exception {
        accountService.deleteTeacher(admin, "rhale", null);

        assertTrue(accountService.getTeachers(admin).isEmpty());
        assertFalse(accountService.logIn("rhale", PASSWORD).isPresent());
        assertRejected("No teacher has the ID admin.", () -> accountService.deleteTeacher(admin, "admin", null));
    }

    @Test
    public void aTeachersCoursesMoveToTheSuccessorBeforeTheAccountIsDeleted() throws Exception {
        Account paul = application.createTeacher("pkerr", "Paul Kerr");
        Course course = application.addCourse(ruth, "MAT101", 1, Term.SPRING, 2020);
        application.courseService.enrollStudent(ruth, course.getId(), "100001", "Tom Hart");
        application.enterTotal(ruth, course, "100001", "85");

        assertRejected("Ruth Hale has 1 course(s). Choose a teacher to take them over.", () -> accountService.deleteTeacher(admin, "rhale", ""));
        assertRejected("The courses must go to a different teacher.", () -> accountService.deleteTeacher(admin, "rhale", "RHALE"));
        assertRejected("No teacher has the ID admin.", () -> accountService.deleteTeacher(admin, "rhale", "admin"));

        accountService.deleteTeacher(admin, "rhale", "pkerr");

        List<Course> paulsCourses = application.courseService.getCourses(paul);
        assertEquals(1, paulsCourses.size());
        assertEquals(1, accountService.getCourseCountsByTeacher().get("pkerr").intValue());
        assertEquals("85", application.resultService.getGradeSheet(paulsCourses.get(0)).get(0).getTotal().get().stripTrailingZeros().toPlainString());
        assertEquals(1, accountService.getTeachers(admin).size());
    }

    @Test
    public void theRightSecurityAnswerLetsAUserChooseANewPassword() throws Exception {
        PasswordRecovery recovery = accountService.verifyRecovery(" admin ", SECURITY_QUESTION, " YORK ");
        accountService.resetPassword(recovery, "newpass123", "newpass123");

        assertTrue(accountService.logIn("admin", "newpass123").isPresent());
    }

    @Test
    public void aRecoveryCannotSetAPasswordOnceTheAccountIsDeleted() throws Exception {
        PasswordRecovery recovery = accountService.verifyRecovery("rhale", SECURITY_QUESTION, SECURITY_ANSWER);
        accountService.deleteTeacher(admin, "rhale", null);

        assertRejected("The account no longer exists.", () -> accountService.resetPassword(recovery, "newpass123", "newpass123"));
    }

    @Test
    public void aFailedRecoveryDoesNotSayWhatWasWrong() {
        String message = "The user ID, security question, and answer do not match.";
        assertRejected(message, () -> accountService.verifyRecovery("nobody", SECURITY_QUESTION, SECURITY_ANSWER));
        assertRejected(message, () -> accountService.verifyRecovery("rhale", SecurityQuestion.FAVOURITE_FOOD, SECURITY_ANSWER));
        assertRejected(message, () -> accountService.verifyRecovery("rhale", SECURITY_QUESTION, "Leeds"));
    }
}
