package com.result.repository;

import com.result.exception.DataAccessException;
import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.Course;
import com.result.model.Enrollment;
import com.result.model.Gender;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Marks;
import com.result.model.Position;
import com.result.model.Profile;
import com.result.model.Role;
import com.result.model.SecurityQuestion;
import com.result.model.Semester;
import com.result.model.Student;
import com.result.model.Term;
import com.result.security.HashedSecret;
import com.result.support.TestData;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Optional;

import static com.result.support.TestData.date;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class DatabaseTest {

    private static final HashedSecret SECRET = HashedSecret.fromEncoded("c2FsdA==", "aGFzaA==");

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void openingAFileCreatesItsFolderAndKeepsTheData() {
        Path file = temporaryFolder.getRoot().toPath().resolve("nested").resolve("results.db");

        try (Database database = Database.open(file)) {
            new StudentRepository(database).insert(new Student("100001", "Tom Hart"));
        }

        try (Database reopenedDatabase = Database.open(file)) {
            assertEquals("Tom Hart", new StudentRepository(reopenedDatabase).findById("100001").get().getName());
        }

        assertTrue(Files.isRegularFile(file));
    }

    @Test
    public void aDatabaseWithAnotherTableLayoutIsRefused() throws Exception {
        Path file = temporaryFolder.getRoot().toPath().resolve("old.db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE teacher (teacher_id TEXT PRIMARY KEY)");
        }

        DataAccessException error = assertThrows(DataAccessException.class, () -> Database.open(file));

        assertTrue(error.getMessage().contains("different version of the application"));
    }

    @Test
    public void aNewDatabaseRecordsTheVersionOfItsTableLayout() throws Exception {
        Path file = temporaryFolder.getRoot().toPath().resolve("new.db");
        Database.open(file).close();

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file); Statement statement = connection.createStatement();
            ResultSet result = statement.executeQuery("PRAGMA user_version")) {
            assertEquals(1, result.getInt(1));
        }
    }

    @Test
    public void aFileThatIsNotADatabaseIsRefusedAndLeftClosed() throws Exception {
        Path file = temporaryFolder.getRoot().toPath().resolve("notes.db");
        Files.write(file, "These are notes, not a database.".getBytes(StandardCharsets.UTF_8));

        assertThrows(DataAccessException.class, () -> Database.open(file));

        Files.delete(file);
    }

    @Test
    public void aFailedTransactionSavesNothing() {
        try (Database database = Database.inMemory()) {
            StudentRepository studentRepository = new StudentRepository(database);
            ValidationException error = assertThrows(ValidationException.class, () -> database.runInTransaction(() -> {
                studentRepository.insert(new Student("100001", "Tom Hart"));
                throw new ValidationException("Stop");
            }));

            assertEquals("Stop", error.getMessage());
            assertFalse(studentRepository.findById("100001").isPresent());
        }
    }

    @Test
    public void foreignKeysAreEnforced() {
        try (Database database = Database.inMemory()) {
            new StudentRepository(database).insert(new Student("100001", "Tom Hart"));

            DataAccessException error =
                assertThrows(DataAccessException.class, () -> new EnrollmentRepository(database).insert(Enrollment.of(42, "100001")));

            assertTrue(error.getMessage().contains("FOREIGN KEY"));
        }
    }

    @Test
    public void studentIdsAreNotCaseSensitive() {
        try (Database database = Database.inMemory()) {
            StudentRepository studentRepository = new StudentRepository(database);
            studentRepository.insert(new Student("AB-0001", "Tom Hart"));

            assertEquals("AB-0001", studentRepository.findById("ab-0001").get().getStudentId());
        }
    }

    @Test
    public void quizMarksAreSavedWithTheEnrollmentAndGoWithIt() {
        try (Database database = Database.inMemory()) {
            Profile profile = new Profile("Ruth Hale", date("12-06-1971"), Gender.FEMALE, null, null);
            new AccountRepository(database).insert(new Account(
                "rhale", Role.TEACHER, profile, Position.PROFESSOR, SECRET, SecurityQuestion.BIRTH_CITY, SECRET
            ));
            Course course = new CourseRepository(database).insert(new Course(
                0, "rhale", "MAT101", "Differential & Integral Calculus", TestData.THEORY_ONLY, 1, new Semester(Term.SPRING, 2020),
                MarkScheme.standard(TestData.THEORY_ONLY)
            ));
            new StudentRepository(database).insert(new Student("100001", "Tom Hart"));
            EnrollmentRepository enrollmentRepository = new EnrollmentRepository(database);
            Marks marks = TestData.totalOf("41")
                .withMark(MarkItem.quiz(1), new BigDecimal("6"))
                .withMark(MarkItem.quiz(3), new BigDecimal("8.5"))
                .withMark(MarkItem.of(MarkComponent.MID_TERM_1), new BigDecimal("17"));
            Enrollment enrollment = new Enrollment(course.getId(), "100001", marks, null);
            enrollmentRepository.insert(enrollment);

            Enrollment loaded = enrollmentRepository.find(course.getId(), "100001").get();
            assertEquals(Optional.of(new BigDecimal("6.00")), loaded.getMarks().getMark(MarkItem.quiz(1)));
            assertEquals(Optional.empty(), loaded.getMarks().getMark(MarkItem.quiz(2)));
            assertEquals(Optional.of(new BigDecimal("8.50")), loaded.getMarks().getMark(MarkItem.quiz(3)));
            assertEquals(Optional.of(new BigDecimal("41.00")), loaded.getMarks().getMark(TestData.FINAL));
            assertEquals(4, enrollmentRepository.findByStudent("100001").get(0).getMarks().getMarkedItems().size());

            enrollmentRepository.delete(course.getId(), "100001");
            enrollmentRepository.insert(Enrollment.of(course.getId(), "100001"));
            assertTrue(enrollmentRepository.findByCourse(course.getId()).get(0).getMarks().getMarkedItems().isEmpty());
        }
    }
}
