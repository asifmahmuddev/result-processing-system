package com.result.repository;

import com.result.config.AcademicConfig;
import com.result.model.Course;
import com.result.model.CourseCredits;
import com.result.model.MarkComponent;
import com.result.model.MarkScheme;
import com.result.model.Semester;
import com.result.model.Term;

import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class CourseRepository extends JdbcRepository {

    private static final RowMapper<Course> COURSE_MAPPER = row -> new Course(
        row.getLong("course_id"),
        row.getString("teacher_id"),
        row.getString("code"),
        row.getString("title"),
        new CourseCredits(readDecimal(row, "theory_credit", AcademicConfig.CREDIT_SCALE), readDecimal(row, "lab_credit", AcademicConfig.CREDIT_SCALE)),
        row.getInt("section"),
        new Semester(Term.valueOf(row.getString("term")), row.getInt("year")),
        new MarkScheme(
            row.getInt("quiz_count"),
            row.getInt("counted_quiz_count"),
            row.getInt("quiz_maximum"),
            row.getInt("mid_term_1_maximum"),
            row.getInt("mid_term_2_maximum"),
            row.getInt("final_maximum"),
            row.getInt("lab_maximum"),
            row.getInt("extra_maximum")
        )
    );

    public CourseRepository(Database database) {
        super(database);
    }

    public Optional<Course> findById(long courseId) {
        return queryFirst("SELECT * FROM course WHERE course_id = ?", COURSE_MAPPER, courseId);
    }

    public List<Course> findByTeacher(String teacherId) {
        return query("SELECT * FROM course WHERE teacher_id = ?", COURSE_MAPPER, teacherId).stream()
            .sorted(Course.NEWEST_FIRST)
            .collect(Collectors.toList());
    }

    public List<Course> findByStudent(String studentId) {
        return query(
            "SELECT course.* FROM course JOIN enrollment ON enrollment.course_id = course.course_id WHERE enrollment.student_id = ?",
            COURSE_MAPPER,
            studentId
        );
    }

    /**
     * Returns every course that any student of the given course takes, the given course included.
     */
    public List<Course> findByStudentsOf(long courseId) {
        return query(
            "SELECT DISTINCT course.* FROM course JOIN enrollment ON enrollment.course_id = course.course_id"
                + " WHERE enrollment.student_id IN (" + EnrollmentRepository.STUDENT_IDS_OF_COURSE + ")",
            COURSE_MAPPER,
            courseId
        );
    }

    /**
     * Returns each teacher's number of courses, keyed by teacher ID; teachers without courses are left out.
     */
    public Map<String, Integer> countByTeacher() {
        return query("SELECT teacher_id, COUNT(*) FROM course GROUP BY teacher_id", row -> new SimpleImmutableEntry<>(row.getString(1), row.getInt(2)))
            .stream()
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /**
     * Returns whether a course other than the excluded one already uses this code, section, and semester.
     */
    public boolean existsSection(String code, int section, Semester semester, long excludedCourseId) {
        return exists(
            "SELECT 1 FROM course WHERE code = ? AND section = ? AND term = ? AND year = ? AND course_id <> ?",
            code,
            section,
            semester.getTerm(),
            semester.getYear(),
            excludedCourseId
        );
    }

    /**
     * Saves a new course and returns it with the ID the database gave it.
     */
    public Course insert(Course course) {
        MarkScheme scheme = course.getMarkScheme();
        long courseId = insertReturningKey(
            "INSERT INTO course (teacher_id, code, title, theory_credit, lab_credit, section, term, year, quiz_count, counted_quiz_count,"
                + " quiz_maximum, mid_term_1_maximum, mid_term_2_maximum, final_maximum, lab_maximum, extra_maximum)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            course.getTeacherId(),
            course.getCode(),
            course.getTitle(),
            course.getCredits().getTheory(),
            course.getCredits().getLab(),
            course.getSection(),
            course.getSemester().getTerm(),
            course.getSemester().getYear(),
            scheme.getQuizCount(),
            scheme.getCountedQuizCount(),
            scheme.getMaximum(MarkComponent.QUIZ),
            scheme.getMaximum(MarkComponent.MID_TERM_1),
            scheme.getMaximum(MarkComponent.MID_TERM_2),
            scheme.getMaximum(MarkComponent.FINAL),
            scheme.getMaximum(MarkComponent.LAB),
            scheme.getMaximum(MarkComponent.EXTRA)
        );
        return course.withId(courseId);
    }

    public void update(Course course) {
        MarkScheme scheme = course.getMarkScheme();
        executeUpdate(
            "UPDATE course SET code = ?, title = ?, theory_credit = ?, lab_credit = ?, section = ?, term = ?, year = ?, quiz_count = ?,"
                + " counted_quiz_count = ?, quiz_maximum = ?, mid_term_1_maximum = ?, mid_term_2_maximum = ?, final_maximum = ?, lab_maximum = ?,"
                + " extra_maximum = ? WHERE course_id = ?",
            course.getCode(),
            course.getTitle(),
            course.getCredits().getTheory(),
            course.getCredits().getLab(),
            course.getSection(),
            course.getSemester().getTerm(),
            course.getSemester().getYear(),
            scheme.getQuizCount(),
            scheme.getCountedQuizCount(),
            scheme.getMaximum(MarkComponent.QUIZ),
            scheme.getMaximum(MarkComponent.MID_TERM_1),
            scheme.getMaximum(MarkComponent.MID_TERM_2),
            scheme.getMaximum(MarkComponent.FINAL),
            scheme.getMaximum(MarkComponent.LAB),
            scheme.getMaximum(MarkComponent.EXTRA),
            course.getId()
        );
    }

    public void moveToTeacher(String fromTeacherId, String toTeacherId) {
        executeUpdate("UPDATE course SET teacher_id = ? WHERE teacher_id = ?", toTeacherId, fromTeacherId);
    }

    /**
     * Deletes the course together with its enrollments and quiz marks.
     */
    public void delete(long courseId) {
        executeUpdate("DELETE FROM course WHERE course_id = ?", courseId);
    }
}
