package com.result.service;

import com.result.config.ValidationRule;
import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.repository.CatalogRepository;
import com.result.repository.Database;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class CatalogService {

    private static final String COURSE_CODE_FIELD = "Course code";
    private static final String COURSE_TITLE_FIELD = "Course title";

    private static final String ADMIN_ONLY_MESSAGE = "Only the admin can change the course catalog.";
    private static final String CODE_TAKEN_MESSAGE_FORMAT = "%s is already in the catalog.";
    private static final String NOT_IN_CATALOG_MESSAGE_FORMAT = "%s is not in the catalog.";

    private final Database database;
    private final CatalogRepository catalogRepository;

    public CatalogService(Database database, CatalogRepository catalogRepository) {
        this.database = Objects.requireNonNull(database, "database");
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
    }

    /**
     * Returns every catalog course, ordered by code.
     */
    public List<CatalogCourse> getCourses() {
        return catalogRepository.findAll();
    }

    public CatalogCourse addCourse(Account admin, String code, String title, CourseCreditsInput credits) throws ValidationException {
        requireAdmin(admin);
        CatalogCourse course = readCourse(code, title, credits);
        return database.callInTransaction(() -> {
            if (catalogRepository.existsByCode(course.getCode())) {
                throw new ValidationException(String.format(CODE_TAKEN_MESSAGE_FORMAT, course.getCode()));
            }

            catalogRepository.insert(course);
            return course;
        });
    }

    /**
     * Changes the title and credits of the catalog course with this code.
     */
    public CatalogCourse updateCourse(Account admin, String code, String title, CourseCreditsInput credits) throws ValidationException {
        requireAdmin(admin);
        CatalogCourse course = readCourse(code, title, credits);
        return database.callInTransaction(() -> {
            requireExisting(course.getCode());
            catalogRepository.update(course);
            return course;
        });
    }

    public void removeCourse(Account admin, String code) throws ValidationException {
        requireAdmin(admin);
        String validCode = readCode(code);
        database.runInTransaction(() -> {
            requireExisting(validCode);
            catalogRepository.delete(validCode);
        });
    }

    private static CatalogCourse readCourse(String code, String title, CourseCreditsInput credits) throws ValidationException {
        String validCode = readCode(code);
        String validTitle = InputValidator.requireText(title, ValidationRule.COURSE_TITLE, COURSE_TITLE_FIELD);
        return new CatalogCourse(validCode, validTitle, InputValidator.parseCourseCredits(credits));
    }

    private static String readCode(String code) throws ValidationException {
        return InputValidator.requireText(code, ValidationRule.COURSE_CODE, COURSE_CODE_FIELD).toUpperCase(Locale.ROOT);
    }

    private void requireExisting(String code) throws ValidationException {
        if (!catalogRepository.existsByCode(code)) {
            throw new ValidationException(String.format(NOT_IN_CATALOG_MESSAGE_FORMAT, code));
        }
    }

    private static void requireAdmin(Account account) throws ValidationException {
        if (account == null || !account.isAdmin()) {
            throw new ValidationException(ADMIN_ONLY_MESSAGE);
        }
    }
}
