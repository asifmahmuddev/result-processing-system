package com.result.repository;

import com.result.exception.DataAccessException;
import com.result.exception.ValidationException;
import com.result.util.CheckedRunnable;
import com.result.util.CheckedSupplier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;

public final class Database implements AutoCloseable {

    private static final String JDBC_URL_PREFIX = "jdbc:sqlite:";
    private static final String IN_MEMORY_NAME = ":memory:";
    private static final String ENABLE_FOREIGN_KEYS = "PRAGMA foreign_keys = ON";
    private static final String COUNT_TABLES = "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table'";
    private static final String READ_SCHEMA_VERSION = "PRAGMA user_version";
    private static final String WRITE_SCHEMA_VERSION = "PRAGMA user_version = ";
    // Stored in the database file; a new table layout needs a new number.
    private static final int SCHEMA_VERSION = 1;
    private static final String OTHER_VERSION_MESSAGE_FORMAT =
        "The database %s was made by a different version of the application. Move the file away to start with an empty database.";

    private static final List<String> SCHEMA = Arrays.asList(
        "CREATE TABLE IF NOT EXISTS account ("
            + " account_id TEXT NOT NULL PRIMARY KEY COLLATE NOCASE,"
            + " role TEXT NOT NULL,"
            + " name TEXT NOT NULL,"
            + " date_of_birth TEXT NOT NULL,"
            + " gender TEXT NOT NULL,"
            + " email TEXT,"
            + " phone TEXT,"
            + " position TEXT,"
            + " password_salt TEXT NOT NULL,"
            + " password_hash TEXT NOT NULL,"
            + " security_question TEXT NOT NULL,"
            + " answer_salt TEXT NOT NULL,"
            + " answer_hash TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS catalog_course ("
            + " code TEXT NOT NULL PRIMARY KEY COLLATE NOCASE,"
            + " title TEXT NOT NULL,"
            + " theory_credit REAL NOT NULL,"
            + " lab_credit REAL NOT NULL)",
        "CREATE TABLE IF NOT EXISTS student ("
            + " student_id TEXT NOT NULL PRIMARY KEY COLLATE NOCASE,"
            + " name TEXT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS course ("
            + " course_id INTEGER PRIMARY KEY AUTOINCREMENT,"
            + " teacher_id TEXT NOT NULL COLLATE NOCASE REFERENCES account (account_id),"
            + " code TEXT NOT NULL COLLATE NOCASE,"
            + " title TEXT NOT NULL,"
            + " theory_credit REAL NOT NULL,"
            + " lab_credit REAL NOT NULL,"
            + " section INTEGER NOT NULL,"
            + " term TEXT NOT NULL,"
            + " year INTEGER NOT NULL,"
            + " quiz_count INTEGER NOT NULL,"
            + " counted_quiz_count INTEGER NOT NULL,"
            + " quiz_maximum INTEGER NOT NULL,"
            + " mid_term_1_maximum INTEGER NOT NULL,"
            + " mid_term_2_maximum INTEGER NOT NULL,"
            + " final_maximum INTEGER NOT NULL,"
            + " lab_maximum INTEGER NOT NULL,"
            + " extra_maximum INTEGER NOT NULL,"
            + " UNIQUE (code, section, term, year))",
        "CREATE TABLE IF NOT EXISTS enrollment ("
            + " course_id INTEGER NOT NULL REFERENCES course (course_id) ON DELETE CASCADE,"
            + " student_id TEXT NOT NULL COLLATE NOCASE REFERENCES student (student_id),"
            + " mid_term_1 REAL,"
            + " mid_term_2 REAL,"
            + " final_exam REAL,"
            + " lab REAL,"
            + " extra REAL,"
            + " special_grade TEXT,"
            + " PRIMARY KEY (course_id, student_id))",
        "CREATE TABLE IF NOT EXISTS quiz_mark ("
            + " course_id INTEGER NOT NULL,"
            + " student_id TEXT NOT NULL COLLATE NOCASE,"
            + " quiz_number INTEGER NOT NULL,"
            + " mark REAL NOT NULL,"
            + " PRIMARY KEY (course_id, student_id, quiz_number),"
            + " FOREIGN KEY (course_id, student_id) REFERENCES enrollment (course_id, student_id) ON DELETE CASCADE)",
        "CREATE INDEX IF NOT EXISTS enrollment_student ON enrollment (student_id)",
        "CREATE INDEX IF NOT EXISTS quiz_mark_student ON quiz_mark (student_id)"
    );

    private final Connection connection;

    private Database(Connection connection) {
        this.connection = connection;
    }

    /**
     * Opens the database file, creating the file and its folder when they are missing.
     */
    public static Database open(Path file) {
        try {
            Path folder = file.toAbsolutePath().getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
        } catch (IOException e) {
            throw new DataAccessException("Cannot create the folder for " + file, e);
        }

        return connect(file.toString());
    }

    /**
     * Opens an empty database that lives only in memory, for tests.
     */
    public static Database inMemory() {
        return connect(IN_MEMORY_NAME);
    }

    private static Database connect(String name) {
        try {
            Connection connection = DriverManager.getConnection(JDBC_URL_PREFIX + name);
            try {
                prepareTables(connection, name);
                return new Database(connection);
            } catch (SQLException | RuntimeException e) {
                connection.close();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open the database " + name + ": " + e.getMessage(), e);
        }
    }

    /**
     * Creates the tables of a new database in one transaction, or checks that an existing database has this application's table layout.
     */
    private static void prepareTables(Connection connection, String name) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(ENABLE_FOREIGN_KEYS);
            boolean newDatabase = readNumber(statement, COUNT_TABLES) == 0;
            if (!newDatabase && readNumber(statement, READ_SCHEMA_VERSION) != SCHEMA_VERSION) {
                throw new DataAccessException(String.format(OTHER_VERSION_MESSAGE_FORMAT, name));
            }

            connection.setAutoCommit(false);
            for (String sql : SCHEMA) {
                statement.execute(sql);
            }

            if (newDatabase) {
                statement.execute(WRITE_SCHEMA_VERSION + SCHEMA_VERSION);
            }

            connection.commit();
            connection.setAutoCommit(true);
        }
    }

    private static int readNumber(Statement statement, String sql) throws SQLException {
        try (ResultSet result = statement.executeQuery(sql)) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    Connection getConnection() {
        return connection;
    }

    /**
     * Runs the work in one transaction and returns its result; nothing is saved when the work fails. Work started inside a transaction joins it.
     */
    public <T> T callInTransaction(CheckedSupplier<T> work) throws ValidationException {
        try {
            if (!connection.getAutoCommit()) {
                return work.get();
            }

            connection.setAutoCommit(false);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (ValidationException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("The change could not be saved: " + e.getMessage(), e);
        }
    }

    public void runInTransaction(CheckedRunnable work) throws ValidationException {
        callInTransaction(() -> {
            work.run();
            return null;
        });
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot close the database: " + e.getMessage(), e);
        }
    }
}
