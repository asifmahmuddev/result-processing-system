package com.result;

import com.result.config.DisplayConfigTest;
import com.result.model.AccountTest;
import com.result.model.CatalogCourseTest;
import com.result.model.CourseAttemptTest;
import com.result.model.CourseCreditsTest;
import com.result.model.EnrollmentTest;
import com.result.model.LetterGradeTest;
import com.result.model.MarkItemTest;
import com.result.model.MarkSchemeTest;
import com.result.model.MarksTest;
import com.result.model.ProfileTest;
import com.result.model.SemesterTest;
import com.result.model.TermTest;
import com.result.report.CourseStatisticsTest;
import com.result.report.GradeSheetCsvExporterTest;
import com.result.repository.DatabaseTest;
import com.result.security.HashedSecretTest;
import com.result.service.AccountServiceTest;
import com.result.service.CatalogServiceTest;
import com.result.service.CourseServiceTest;
import com.result.service.InputValidatorTest;
import com.result.service.ResultCalculatorTest;
import com.result.service.ResultServiceTest;
import com.result.util.CsvFormatTest;
import com.result.util.DisplayFormatsTest;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/**
 * New test classes must be added to this list.
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({
    LetterGradeTest.class,
    TermTest.class,
    SemesterTest.class,
    MarkItemTest.class,
    MarksTest.class,
    MarkSchemeTest.class,
    EnrollmentTest.class,
    CourseAttemptTest.class,
    CourseCreditsTest.class,
    CatalogCourseTest.class,
    ProfileTest.class,
    AccountTest.class,
    HashedSecretTest.class,
    DatabaseTest.class,
    InputValidatorTest.class,
    ResultCalculatorTest.class,
    AccountServiceTest.class,
    CatalogServiceTest.class,
    CourseServiceTest.class,
    ResultServiceTest.class,
    CourseStatisticsTest.class,
    GradeSheetCsvExporterTest.class,
    CsvFormatTest.class,
    DisplayFormatsTest.class,
    DisplayConfigTest.class,
    SampleDataTest.class
})
public class AllTests {}
