package com.result.service;

import com.result.repository.AccountRepository;
import com.result.repository.CatalogRepository;
import com.result.repository.CourseRepository;
import com.result.repository.Database;
import com.result.repository.EnrollmentRepository;
import com.result.repository.StudentRepository;

import java.util.Objects;

public final class ApplicationServices {

    private final AccountService accountService;
    private final CatalogService catalogService;
    private final CourseService courseService;
    private final ResultService resultService;

    public ApplicationServices(AccountService accountService, CatalogService catalogService, CourseService courseService, ResultService resultService) {
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.catalogService = Objects.requireNonNull(catalogService, "catalogService");
        this.courseService = Objects.requireNonNull(courseService, "courseService");
        this.resultService = Objects.requireNonNull(resultService, "resultService");
    }

    public static ApplicationServices create(Database database) {
        AccountRepository accountRepository = new AccountRepository(database);
        CatalogRepository catalogRepository = new CatalogRepository(database);
        CourseRepository courseRepository = new CourseRepository(database);
        StudentRepository studentRepository = new StudentRepository(database);
        EnrollmentRepository enrollmentRepository = new EnrollmentRepository(database);
        return new ApplicationServices(
            new AccountService(database, accountRepository, courseRepository),
            new CatalogService(database, catalogRepository),
            new CourseService(database, catalogRepository, courseRepository, studentRepository, enrollmentRepository),
            new ResultService(courseRepository, studentRepository, enrollmentRepository)
        );
    }

    public AccountService getAccountService() {
        return accountService;
    }

    public CatalogService getCatalogService() {
        return catalogService;
    }

    public CourseService getCourseService() {
        return courseService;
    }

    public ResultService getResultService() {
        return resultService;
    }
}
