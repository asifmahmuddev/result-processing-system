package com.result.repository;

import com.result.model.Student;

import java.util.List;
import java.util.Optional;

/**
 * Student IDs are not case-sensitive.
 */
public final class StudentRepository extends JdbcRepository {

    private static final RowMapper<Student> STUDENT_MAPPER = row -> new Student(row.getString("student_id"), row.getString("name"));

    private static final String NOT_ENROLLED_CONDITION =
        "NOT EXISTS (SELECT 1 FROM enrollment WHERE enrollment.student_id = student.student_id)";

    public StudentRepository(Database database) {
        super(database);
    }

    public Optional<Student> findById(String studentId) {
        return queryFirst("SELECT * FROM student WHERE student_id = ?", STUDENT_MAPPER, studentId);
    }

    public List<Student> findAll() {
        return query("SELECT * FROM student ORDER BY student_id", STUDENT_MAPPER);
    }

    public List<Student> findByCourse(long courseId) {
        return query(
            "SELECT student.* FROM student JOIN enrollment ON enrollment.student_id = student.student_id WHERE enrollment.course_id = ?"
                + " ORDER BY student.student_id",
            STUDENT_MAPPER,
            courseId
        );
    }

    public void insert(Student student) {
        executeUpdate("INSERT INTO student (student_id, name) VALUES (?, ?)", student.getStudentId(), student.getName());
    }

    public void updateName(Student student) {
        executeUpdate("UPDATE student SET name = ? WHERE student_id = ?", student.getName(), student.getStudentId());
    }

    public void deleteIfNotEnrolled(String studentId) {
        executeUpdate("DELETE FROM student WHERE student_id = ? AND " + NOT_ENROLLED_CONDITION, studentId);
    }

    public void deleteAllNotEnrolled() {
        executeUpdate("DELETE FROM student WHERE " + NOT_ENROLLED_CONDITION);
    }
}
