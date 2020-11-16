package com.result.repository;

import com.result.config.AcademicConfig;
import com.result.model.Enrollment;
import com.result.model.LetterGrade;
import com.result.model.MarkComponent;
import com.result.model.MarkItem;
import com.result.model.Marks;
import com.result.model.Semester;

import java.math.BigDecimal;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Quiz marks are kept in a table of their own, one row per quiz.
 */
public final class EnrollmentRepository extends JdbcRepository {

    // A subquery for the IDs of the students of the course given as its parameter.
    static final String STUDENT_IDS_OF_COURSE = "SELECT student_id FROM enrollment WHERE course_id = ?";

    private static final Map<MarkComponent, String> MARK_COLUMNS = createMarkColumns();

    private static final RowMapper<Enrollment> ENROLLMENT_MAPPER = row -> {
        Marks marks = Marks.NONE;
        for (Map.Entry<MarkComponent, String> column : MARK_COLUMNS.entrySet()) {
            marks = marks.withMark(MarkItem.of(column.getKey()), readDecimal(row, column.getValue(), AcademicConfig.MARK_SCALE));
        }

        String specialGrade = row.getString("special_grade");
        return new Enrollment(
            row.getLong("course_id"),
            row.getString("student_id"),
            marks,
            specialGrade == null ? null : LetterGrade.valueOf(specialGrade)
        );
    };

    private static final RowMapper<QuizMark> QUIZ_MARK_MAPPER = row -> new QuizMark(
        row.getLong("course_id"),
        row.getString("student_id"),
        MarkItem.quiz(row.getInt("quiz_number")),
        readDecimal(row, "mark", AcademicConfig.MARK_SCALE)
    );

    public EnrollmentRepository(Database database) {
        super(database);
    }

    private static Map<MarkComponent, String> createMarkColumns() {
        Map<MarkComponent, String> columns = new EnumMap<>(MarkComponent.class);
        columns.put(MarkComponent.MID_TERM_1, "mid_term_1");
        columns.put(MarkComponent.MID_TERM_2, "mid_term_2");
        columns.put(MarkComponent.FINAL, "final_exam");
        columns.put(MarkComponent.LAB, "lab");
        columns.put(MarkComponent.EXTRA, "extra");
        return Collections.unmodifiableMap(columns);
    }

    public List<Enrollment> findByCourse(long courseId) {
        return addQuizMarks(
            query("SELECT * FROM enrollment WHERE course_id = ? ORDER BY student_id", ENROLLMENT_MAPPER, courseId),
            query("SELECT * FROM quiz_mark WHERE course_id = ?", QUIZ_MARK_MAPPER, courseId)
        );
    }

    public List<Enrollment> findByStudent(String studentId) {
        return addQuizMarks(
            query("SELECT * FROM enrollment WHERE student_id = ?", ENROLLMENT_MAPPER, studentId),
            query("SELECT * FROM quiz_mark WHERE student_id = ?", QUIZ_MARK_MAPPER, studentId)
        );
    }

    /**
     * Returns every enrollment of the students of the given course, in that course and in all their other courses.
     */
    public List<Enrollment> findByStudentsOf(long courseId) {
        return addQuizMarks(
            query("SELECT * FROM enrollment WHERE student_id IN (" + STUDENT_IDS_OF_COURSE + ")", ENROLLMENT_MAPPER, courseId),
            query("SELECT * FROM quiz_mark WHERE student_id IN (" + STUDENT_IDS_OF_COURSE + ")", QUIZ_MARK_MAPPER, courseId)
        );
    }

    public Optional<Enrollment> find(long courseId, String studentId) {
        return addQuizMarks(
            query("SELECT * FROM enrollment WHERE course_id = ? AND student_id = ?", ENROLLMENT_MAPPER, courseId, studentId),
            query("SELECT * FROM quiz_mark WHERE course_id = ? AND student_id = ?", QUIZ_MARK_MAPPER, courseId, studentId)
        ).stream().findFirst();
    }

    public void insert(Enrollment enrollment) {
        executeUpdate(
            "INSERT INTO enrollment (course_id, student_id, special_grade) VALUES (?, ?, ?)",
            enrollment.getCourseId(),
            enrollment.getStudentId(),
            enrollment.getSpecialGrade().orElse(null)
        );
        updateMarks(enrollment);
    }

    public void updateMarks(Enrollment enrollment) {
        Marks marks = enrollment.getMarks();
        executeUpdate(
            "UPDATE enrollment SET mid_term_1 = ?, mid_term_2 = ?, final_exam = ?, lab = ?, extra = ? WHERE course_id = ? AND student_id = ?",
            readMark(marks, MarkComponent.MID_TERM_1),
            readMark(marks, MarkComponent.MID_TERM_2),
            readMark(marks, MarkComponent.FINAL),
            readMark(marks, MarkComponent.LAB),
            readMark(marks, MarkComponent.EXTRA),
            enrollment.getCourseId(),
            enrollment.getStudentId()
        );
        executeUpdate("DELETE FROM quiz_mark WHERE course_id = ? AND student_id = ?", enrollment.getCourseId(), enrollment.getStudentId());
        for (MarkItem item : marks.getMarkedItems()) {
            if (item.isQuiz()) {
                executeUpdate(
                    "INSERT INTO quiz_mark (course_id, student_id, quiz_number, mark) VALUES (?, ?, ?, ?)",
                    enrollment.getCourseId(),
                    enrollment.getStudentId(),
                    item.getQuizNumber(),
                    marks.getMark(item).orElse(null)
                );
            }
        }
    }

    public void updateSpecialGrade(Enrollment enrollment) {
        executeUpdate(
            "UPDATE enrollment SET special_grade = ? WHERE course_id = ? AND student_id = ?",
            enrollment.getSpecialGrade().orElse(null),
            enrollment.getCourseId(),
            enrollment.getStudentId()
        );
    }

    /**
     * Removes the student from the course together with the student's quiz marks there.
     */
    public void delete(long courseId, String studentId) {
        executeUpdate("DELETE FROM enrollment WHERE course_id = ? AND student_id = ?", courseId, studentId);
    }

    /**
     * Returns each course's number of students, keyed by course ID; courses without students are left out.
     */
    public Map<Long, Integer> countStudentsByCourse() {
        return query("SELECT course_id, COUNT(*) FROM enrollment GROUP BY course_id", row -> new SimpleImmutableEntry<>(row.getLong(1), row.getInt(2)))
            .stream()
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /**
     * Returns the course, other than the excluded one, in which the student already takes this course code in the same semester.
     */
    public Optional<Long> findOtherSectionInSemester(String studentId, String code, Semester semester, long excludedCourseId) {
        return queryFirst(
            "SELECT course.course_id FROM enrollment JOIN course ON course.course_id = enrollment.course_id"
                + " WHERE enrollment.student_id = ? AND course.code = ? AND course.term = ? AND course.year = ? AND course.course_id <> ?",
            row -> row.getLong(1),
            studentId,
            code,
            semester.getTerm(),
            semester.getYear(),
            excludedCourseId
        );
    }

    /**
     * Returns a student of the course who already takes another section of this course code in the given semester.
     */
    public Optional<String> findStudentInOtherSection(long courseId, String code, Semester semester) {
        return queryFirst(
            "SELECT mine.student_id FROM enrollment mine"
                + " JOIN enrollment other ON other.student_id = mine.student_id AND other.course_id <> mine.course_id"
                + " JOIN course ON course.course_id = other.course_id"
                + " WHERE mine.course_id = ? AND course.code = ? AND course.term = ? AND course.year = ?",
            row -> row.getString(1),
            courseId,
            code,
            semester.getTerm(),
            semester.getYear()
        );
    }

    private static BigDecimal readMark(Marks marks, MarkComponent component) {
        return marks.getMark(MarkItem.of(component)).orElse(null);
    }

    private static List<Enrollment> addQuizMarks(List<Enrollment> enrollments, List<QuizMark> quizMarks) {
        Map<String, List<QuizMark>> quizMarksByEnrollment = quizMarks.stream().collect(Collectors.groupingBy(QuizMark::getEnrollmentKey));
        return enrollments.stream().map(enrollment -> {
            String enrollmentKey = toEnrollmentKey(enrollment.getCourseId(), enrollment.getStudentId());
            Marks marks = enrollment.getMarks();
            for (QuizMark quizMark : quizMarksByEnrollment.getOrDefault(enrollmentKey, Collections.emptyList())) {
                marks = marks.withMark(quizMark.getItem(), quizMark.getMark());
            }

            return enrollment.withMarks(marks);
        }).collect(Collectors.toList());
    }

    /**
     * Ignores case, as the database does.
     */
    private static String toEnrollmentKey(long courseId, String studentId) {
        return courseId + "/" + studentId.toLowerCase(Locale.ROOT);
    }

    private static final class QuizMark {

        private final long courseId;
        private final String studentId;
        private final MarkItem item;
        private final BigDecimal mark;

        QuizMark(long courseId, String studentId, MarkItem item, BigDecimal mark) {
            this.courseId = courseId;
            this.studentId = studentId;
            this.item = item;
            this.mark = mark;
        }

        String getEnrollmentKey() {
            return toEnrollmentKey(courseId, studentId);
        }

        MarkItem getItem() {
            return item;
        }

        BigDecimal getMark() {
            return mark;
        }
    }
}
