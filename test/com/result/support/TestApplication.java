package com.result.support;

import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.CourseCredits;
import com.result.model.Gender;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Position;
import com.result.model.SecurityQuestion;
import com.result.model.Term;
import com.result.repository.Database;
import com.result.service.AccountService;
import com.result.service.ApplicationServices;
import com.result.service.CatalogService;
import com.result.service.CourseCreditsInput;
import com.result.service.CourseService;
import com.result.service.MarkSchemeInput;
import com.result.service.ProfileInput;
import com.result.service.ResultService;

import java.math.BigDecimal;

/**
 * Fully wired services on an in-memory database that already has the admin account and the courses of TestData.CATALOG.
 */
public final class TestApplication implements AutoCloseable {

    public static final String PASSWORD = "secret123";
    public static final SecurityQuestion SECURITY_QUESTION = SecurityQuestion.BIRTH_CITY;
    public static final String SECURITY_ANSWER = "York";

    private static final String ADMIN_ID = "admin";
    private static final String DATE_OF_BIRTH = "14-03-1980";

    public final AccountService accountService;
    public final CatalogService catalogService;
    public final CourseService courseService;
    public final ResultService resultService;
    public final Account admin;

    private final Database database = Database.inMemory();

    public TestApplication() throws ValidationException {
        ApplicationServices services = ApplicationServices.create(database);
        accountService = services.getAccountService();
        catalogService = services.getCatalogService();
        courseService = services.getCourseService();
        resultService = services.getResultService();
        admin = accountService.setUpAdmin(ADMIN_ID, profile("Neil Lane", null), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER);
        for (CatalogCourse course : TestData.CATALOG) {
            catalogService.addCourse(admin, course.getCode(), course.getTitle(), creditsInput(course.getCredits()));
        }
    }

    public static CourseCreditsInput creditsInput(CourseCredits credits) {
        return new CourseCreditsInput(credits.hasTheory(), credits.getTheory().toPlainString(), credits.hasLab(), credits.getLab().toPlainString());
    }

    public static ProfileInput profile(String name, Position position) {
        return new ProfileInput(name, DATE_OF_BIRTH, Gender.FEMALE, "", "", position);
    }

    public Account createTeacher(String teacherId, String name) throws ValidationException {
        return accountService.createTeacher(
            admin, teacherId, profile(name, Position.LECTURER), PASSWORD, PASSWORD, SECURITY_QUESTION, SECURITY_ANSWER
        );
    }

    public CatalogCourse catalogCourse(String code) {
        return catalogService.getCourses().stream()
            .filter(course -> course.getCode().equalsIgnoreCase(code))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(code + " is not in the catalog"));
    }

    public Course addCourse(Account teacher, String code, int section, Term term, int year) throws ValidationException {
        return addCourse(teacher, code, section, term, year, MarkScheme.standard(catalogCourse(code).getCredits()));
    }

    public Course addCourse(Account teacher, String code, int section, Term term, int year, MarkScheme scheme) throws ValidationException {
        return courseService.addCourse(teacher, catalogCourse(code), String.valueOf(section), term, String.valueOf(year), MarkSchemeInput.of(scheme));
    }

    /**
     * Enters marks that add up to the total: each part in turn gets as much of what is left as its maximum allows, and every quiz gets the
     * same mark, so the quiz mark equals it.
     */
    public void enterTotal(Account teacher, Course course, String studentId, String total) throws ValidationException {
        MarkScheme scheme = course.getMarkScheme();
        BigDecimal remaining = new BigDecimal(total);
        BigDecimal quizMark = BigDecimal.ZERO;
        for (MarkItem item : scheme.getItems()) {
            if (!item.getComponent().isRequired()) {
                continue;
            }

            if (item.isQuiz() && item.getQuizNumber() > 1) {
                courseService.updateMark(teacher, course.getId(), studentId, item, quizMark.toPlainString());
                continue;
            }

            BigDecimal mark = remaining.min(scheme.getMaximum(item));
            courseService.updateMark(teacher, course.getId(), studentId, item, mark.toPlainString());
            remaining = remaining.subtract(mark);
            if (item.isQuiz()) {
                quizMark = mark;
            }
        }
    }

    @Override
    public void close() {
        database.close();
    }
}
