package com.result.service;

import com.result.model.Course;
import com.result.model.CourseAttempt;
import com.result.model.CourseResult;
import com.result.model.Enrollment;
import com.result.model.GradeSheetEntry;
import com.result.model.Student;
import com.result.model.Transcript;
import com.result.repository.CourseRepository;
import com.result.repository.EnrollmentRepository;
import com.result.repository.StudentRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ResultService {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;

    public ResultService(CourseRepository courseRepository, StudentRepository studentRepository, EnrollmentRepository enrollmentRepository) {
        this.courseRepository = Objects.requireNonNull(courseRepository, "courseRepository");
        this.studentRepository = Objects.requireNonNull(studentRepository, "studentRepository");
        this.enrollmentRepository = Objects.requireNonNull(enrollmentRepository, "enrollmentRepository");
    }

    /**
     * Returns the course's students, ordered by student ID, with their final grades and CGPAs. All their results are read in a fixed number of queries.
     */
    public List<GradeSheetEntry> getGradeSheet(Course course) {
        Map<Long, Course> coursesById = indexById(courseRepository.findByStudentsOf(course.getId()));
        Map<String, List<Enrollment>> enrollmentsByStudent = enrollmentRepository.findByStudentsOf(course.getId()).stream()
            .collect(Collectors.groupingBy(enrollment -> toStudentKey(enrollment.getStudentId())));
        return studentRepository.findByCourse(course.getId()).stream()
            .map(student -> {
                List<Enrollment> enrollments = enrollmentsByStudent.get(toStudentKey(student.getStudentId()));
                return toGradeSheetEntry(course, student, resolveResults(enrollments, coursesById));
            }).collect(Collectors.toList());
    }

    /**
     * Returns the students whose ID or name contains the query, ignoring case, ordered by student ID. A blank query returns every student.
     */
    public List<Student> findStudents(String query) {
        String searchText = InputValidator.trim(query).toLowerCase(Locale.ROOT);
        return studentRepository.findAll().stream()
            .filter(student -> student.getStudentId().toLowerCase(Locale.ROOT).contains(searchText)
                || student.getName().toLowerCase(Locale.ROOT).contains(searchText))
            .collect(Collectors.toList());
    }

    /**
     * Returns every result of the student, oldest semester first, or an empty result for an unknown student ID.
     */
    public Optional<Transcript> findTranscript(String studentId) {
        return studentRepository.findById(InputValidator.trim(studentId)).map(student -> {
            List<CourseResult> results = resolveResults(
                enrollmentRepository.findByStudent(student.getStudentId()), indexById(courseRepository.findByStudent(student.getStudentId()))
            );
            return new Transcript(student, results, ResultCalculator.summarize(results));
        });
    }

    private static GradeSheetEntry toGradeSheetEntry(Course course, Student student, List<CourseResult> results) {
        CourseResult result = results.stream()
            .filter(candidate -> candidate.getCourse().getId() == course.getId())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(student.getStudentId() + " has no result in course " + course.getId()));
        BigDecimal cgpa = ResultCalculator.summarize(results).getCgpa().orElse(null);
        return new GradeSheetEntry(student, course, result.getEnrollment(), result.getGrade().orElse(null), cgpa);
    }

    private static List<CourseResult> resolveResults(List<Enrollment> enrollments, Map<Long, Course> coursesById) {
        List<CourseAttempt> attempts = enrollments.stream()
            .map(enrollment -> new CourseAttempt(coursesById.get(enrollment.getCourseId()), enrollment))
            .collect(Collectors.toList());
        return ResultCalculator.resolveResults(attempts);
    }

    private static Map<Long, Course> indexById(List<Course> courses) {
        return courses.stream().collect(Collectors.toMap(Course::getId, Function.identity()));
    }

    /**
     * Identifies a student ignoring case, as the database does.
     */
    private static String toStudentKey(String studentId) {
        return studentId.toLowerCase(Locale.ROOT);
    }
}
