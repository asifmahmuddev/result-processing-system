package com.result.service;

import com.result.config.ValidationRule;
import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.CatalogCourse;
import com.result.model.Course;
import com.result.model.Enrollment;
import com.result.model.LetterGrade;
import com.result.model.MarkItem;
import com.result.model.MarkScheme;
import com.result.model.Role;
import com.result.model.Semester;
import com.result.model.Student;
import com.result.model.Term;
import com.result.repository.CatalogRepository;
import com.result.repository.CourseRepository;
import com.result.repository.Database;
import com.result.repository.EnrollmentRepository;
import com.result.repository.StudentRepository;
import com.result.util.DisplayFormats;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public final class CourseService {

    private static final String STUDENT_ID_FIELD = "Student ID";
    private static final String STUDENT_NAME_FIELD = "Student name";
    private static final String CATALOG_COURSE_CHOICE = "course from the catalog";
    private static final String TERM_CHOICE = "term";

    private static final String TEACHERS_ONLY_MESSAGE = "Only teachers can have courses.";
    private static final String NOT_IN_CATALOG_MESSAGE_FORMAT = "%s is no longer in the catalog.";
    private static final String SECTION_EXISTS_MESSAGE_FORMAT = "%s already exists.";
    private static final String COURSE_NOT_FOUND_MESSAGE = "The course no longer exists.";
    private static final String NOT_COURSE_TEACHER_MESSAGE_FORMAT = "Only the teacher of %s can change it.";
    private static final String STUDENT_IN_OTHER_SECTION_MESSAGE_FORMAT = "Student %s already takes %s in another section in %s.";
    private static final String MARKED_ITEM_REMOVED_MESSAGE_FORMAT = "%s has marks for %d student(s). Clear them before removing %s from the scheme.";
    private static final String MARK_ABOVE_NEW_MAXIMUM_MESSAGE_FORMAT = "%s has %s in %s, which is more than the new maximum of %s.";
    private static final String ALREADY_ENROLLED_MESSAGE_FORMAT = "%s is already in this course.";
    private static final String ALREADY_TAKES_COURSE_MESSAGE_FORMAT = "%s already takes %s.";
    private static final String STUDENT_NOT_ENROLLED_MESSAGE_FORMAT = "Student %s is not in this course.";
    private static final String STUDENT_NOT_FOUND_MESSAGE_FORMAT = "Student %s no longer exists.";
    private static final String NAME_MISMATCH_MESSAGE_FORMAT = "Student ID %s belongs to %s. Leave the name blank or enter that name.";
    private static final String NEW_STUDENT_NAME_REQUIRED_MESSAGE_FORMAT = "Student %s is new, so the student name is required.";
    private static final String NOT_IN_SCHEME_MESSAGE_FORMAT = "%s is not part of this course's marks.";
    private static final String GRADE_NOT_ASSIGNABLE_MESSAGE_FORMAT = "Only %s can be given in place of the calculated grade.";

    private final Database database;
    private final CatalogRepository catalogRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseService(Database database, CatalogRepository catalogRepository, CourseRepository courseRepository, StudentRepository studentRepository,
        EnrollmentRepository enrollmentRepository) {
        this.database = Objects.requireNonNull(database, "database");
        this.catalogRepository = Objects.requireNonNull(catalogRepository, "catalogRepository");
        this.courseRepository = Objects.requireNonNull(courseRepository, "courseRepository");
        this.studentRepository = Objects.requireNonNull(studentRepository, "studentRepository");
        this.enrollmentRepository = Objects.requireNonNull(enrollmentRepository, "enrollmentRepository");
    }

    /**
     * Returns the teacher's courses, newest semester first.
     */
    public List<Course> getCourses(Account teacher) {
        return courseRepository.findByTeacher(teacher.getAccountId());
    }

    /**
     * Returns each course's number of students, keyed by course ID; courses without students are left out.
     */
    public Map<Long, Integer> getStudentCountsByCourse() {
        return enrollmentRepository.countStudentsByCourse();
    }

    /**
     * Adds a section of a catalog course with the catalog's current code, title, and credits.
     */
    public Course addCourse(Account teacher, CatalogCourse catalogCourse, String section, Term term, String year, MarkSchemeInput scheme)
        throws ValidationException {
        requireTeacher(teacher);
        InputValidator.requireChoice(catalogCourse, CATALOG_COURSE_CHOICE);
        return database.callInTransaction(() -> {
            Course course = readCourse(0, teacher, requireCatalogCourse(catalogCourse.getCode()), section, term, year, scheme);
            requireFreeSection(course);
            return courseRepository.insert(course);
        });
    }

    /**
     * Changes a course's catalog course, section, semester, or mark scheme. Keeping the code keeps the course's own title and credits; another code copies them
     * from the catalog. The change is refused when an entered mark would not fit the new scheme, or when a student would take two sections of one course in a
     * semester.
     */
    public Course updateCourse(Account teacher, long courseId, CatalogCourse catalogCourse, String section, Term term, String year,
        MarkSchemeInput scheme) throws ValidationException {
        InputValidator.requireChoice(catalogCourse, CATALOG_COURSE_CHOICE);
        return database.callInTransaction(() -> {
            Course existingCourse = requireOwnCourse(teacher, courseId);
            boolean sameCode = catalogCourse.getCode().equalsIgnoreCase(existingCourse.getCode());
            CatalogCourse courseDetails = sameCode ? existingCourse.toCatalogCourse() : requireCatalogCourse(catalogCourse.getCode());
            Course changedCourse = readCourse(courseId, teacher, courseDetails, section, term, year, scheme);

            requireFreeSection(changedCourse);
            requireMarksFit(changedCourse.getMarkScheme(), enrollmentRepository.findByCourse(courseId));
            boolean moved = !sameCode || !changedCourse.getSemester().equals(existingCourse.getSemester());

            if (moved) {
                Optional<String> studentInOtherSection =
                    enrollmentRepository.findStudentInOtherSection(courseId, changedCourse.getCode(), changedCourse.getSemester());
                if (studentInOtherSection.isPresent()) {
                    throw new ValidationException(String.format(
                        STUDENT_IN_OTHER_SECTION_MESSAGE_FORMAT, studentInOtherSection.get(), changedCourse.getCode(), changedCourse.getSemester()
                    ));
                }
            }

            courseRepository.update(changedCourse);
            return changedCourse;
        });
    }

    /**
     * Deletes a course with its students' marks. Students left in no course are deleted too.
     */
    public void deleteCourse(Account teacher, long courseId) throws ValidationException {
        database.runInTransaction(() -> {
            requireOwnCourse(teacher, courseId);
            courseRepository.delete(courseId);
            studentRepository.deleteAllNotEnrolled();
        });
    }

    /**
     * Adds a student to a course. A new student needs a name; for a student who is already registered, the name may be left blank.
     */
    public Student enrollStudent(Account teacher, long courseId, String studentId, String name) throws ValidationException {
        String validStudentId = InputValidator.requireText(studentId, ValidationRule.STUDENT_ID, STUDENT_ID_FIELD);
        String typedName = InputValidator.trim(name);
        return database.callInTransaction(() -> {
            Course course = requireOwnCourse(teacher, courseId);
            Student student = findOrRegisterStudent(validStudentId, typedName);
            if (enrollmentRepository.find(courseId, student.getStudentId()).isPresent()) {
                throw new ValidationException(String.format(ALREADY_ENROLLED_MESSAGE_FORMAT, student.getDisplayName()));
            }

            Optional<Long> otherSectionId =
                enrollmentRepository.findOtherSectionInSemester(student.getStudentId(), course.getCode(), course.getSemester(), courseId);
            if (otherSectionId.isPresent()) {
                String otherSection = courseRepository.findById(otherSectionId.get()).map(Course::getDisplayName).orElse(course.getCode());
                throw new ValidationException(String.format(ALREADY_TAKES_COURSE_MESSAGE_FORMAT, student.getDisplayName(), otherSection));
            }

            enrollmentRepository.insert(Enrollment.of(courseId, student.getStudentId()));
            return student;
        });
    }

    /**
     * Removes a student from a course. A student left in no course is deleted.
     */
    public void removeStudent(Account teacher, long courseId, String studentId) throws ValidationException {
        database.runInTransaction(() -> {
            requireEnrollment(teacher, courseId, studentId);
            enrollmentRepository.delete(courseId, studentId);
            studentRepository.deleteIfNotEnrolled(studentId);
        });
    }

    /**
     * Corrects a student's name, which applies in every course.
     */
    public Student renameStudent(Account teacher, long courseId, String studentId, String newName) throws ValidationException {
        String validName = InputValidator.requireText(newName, ValidationRule.PERSON_NAME, STUDENT_NAME_FIELD);
        return database.callInTransaction(() -> {
            requireEnrollment(teacher, courseId, studentId);
            Student renamedStudent = studentRepository.findById(studentId)
                .orElseThrow(() -> new ValidationException(String.format(STUDENT_NOT_FOUND_MESSAGE_FORMAT, studentId)))
                .withName(validName);

            studentRepository.updateName(renamedStudent);
            return renamedStudent;
        });
    }

    /**
     * Sets one mark, or clears it when the input is blank.
     */
    public Enrollment updateMark(Account teacher, long courseId, String studentId, MarkItem item, String input) throws ValidationException {
        return database.callInTransaction(() -> {
            Course course = requireOwnCourse(teacher, courseId);
            MarkScheme scheme = course.getMarkScheme();
            if (!scheme.includes(item)) {
                throw new ValidationException(String.format(NOT_IN_SCHEME_MESSAGE_FORMAT, item.getLabel()));
            }

            BigDecimal mark = InputValidator.parseMark(input, item.getLabel(), scheme.getMaximum(item));
            Enrollment enrollment = requireEnrollment(course, studentId);
            Enrollment updatedEnrollment = enrollment.withMarks(enrollment.getMarks().withMark(item, mark));
            enrollmentRepository.updateMarks(updatedEnrollment);
            return updatedEnrollment;
        });
    }

    /**
     * Gives a grade in place of the calculated one, or returns to the calculated grade when the grade is null.
     */
    public Enrollment setSpecialGrade(Account teacher, long courseId, String studentId, LetterGrade grade) throws ValidationException {
        if (grade != null && !grade.isTeacherAssignable()) {
            throw new ValidationException(String.format(GRADE_NOT_ASSIGNABLE_MESSAGE_FORMAT, listTeacherAssignableGrades()));
        }

        return database.callInTransaction(() -> {
            Enrollment updatedEnrollment = requireEnrollment(teacher, courseId, studentId).withSpecialGrade(grade);
            enrollmentRepository.updateSpecialGrade(updatedEnrollment);
            return updatedEnrollment;
        });
    }

    private static String listTeacherAssignableGrades() {
        List<String> symbols = LetterGrade.getTeacherAssignableGrades().stream().map(LetterGrade::getSymbol).collect(Collectors.toList());
        int last = symbols.size() - 1;
        return String.join(", ", symbols.subList(0, last)) + ", or " + symbols.get(last);
    }

    private static Course readCourse(long courseId, Account teacher, CatalogCourse catalogCourse, String section, Term term, String year,
        MarkSchemeInput scheme) throws ValidationException {
        int validSection = InputValidator.parseSection(section);
        Term validTerm = InputValidator.requireChoice(term, TERM_CHOICE);
        int validYear = InputValidator.parseYear(year);
        MarkScheme validScheme = InputValidator.parseMarkScheme(scheme, catalogCourse.getCredits());
        return new Course(
            courseId, teacher.getAccountId(), catalogCourse.getCode(), catalogCourse.getTitle(), catalogCourse.getCredits(), validSection,
            new Semester(validTerm, validYear), validScheme
        );
    }

    /**
     * Checks that every entered mark is still part of the scheme and within its new maximum.
     */
    private void requireMarksFit(MarkScheme scheme, List<Enrollment> enrollments) throws ValidationException {
        for (Enrollment enrollment : enrollments) {
            for (MarkItem item : enrollment.getMarks().getMarkedItems()) {
                if (!scheme.includes(item)) {
                    long markedCount = enrollments.stream().filter(other -> other.getMarks().getMark(item).isPresent()).count();
                    throw new ValidationException(String.format(MARKED_ITEM_REMOVED_MESSAGE_FORMAT, item.getLabel(), markedCount, item.getLabel()));
                }

                BigDecimal mark = enrollment.getMarks().getMark(item).orElse(BigDecimal.ZERO);
                if (mark.compareTo(scheme.getMaximum(item)) > 0) {
                    String studentName = studentRepository.findById(enrollment.getStudentId()).map(Student::getDisplayName).orElse(enrollment.getStudentId());
                    throw new ValidationException(String.format(
                        MARK_ABOVE_NEW_MAXIMUM_MESSAGE_FORMAT, studentName, DisplayFormats.formatNumber(mark), item.getLabel(),
                        DisplayFormats.formatNumber(scheme.getMaximum(item))
                    ));
                }
            }
        }
    }

    private static void requireTeacher(Account account) throws ValidationException {
        if (account == null || account.getRole() != Role.TEACHER) {
            throw new ValidationException(TEACHERS_ONLY_MESSAGE);
        }
    }

    private CatalogCourse requireCatalogCourse(String code) throws ValidationException {
        return catalogRepository.findByCode(code).orElseThrow(() -> new ValidationException(String.format(NOT_IN_CATALOG_MESSAGE_FORMAT, code)));
    }

    private void requireFreeSection(Course course) throws ValidationException {
        if (courseRepository.existsSection(course.getCode(), course.getSection(), course.getSemester(), course.getId())) {
            throw new ValidationException(String.format(SECTION_EXISTS_MESSAGE_FORMAT, course.getDisplayName()));
        }
    }

    private Course requireOwnCourse(Account teacher, long courseId) throws ValidationException {
        Course course = courseRepository.findById(courseId).orElseThrow(() -> new ValidationException(COURSE_NOT_FOUND_MESSAGE));
        if (!course.getTeacherId().equalsIgnoreCase(teacher.getAccountId())) {
            throw new ValidationException(String.format(NOT_COURSE_TEACHER_MESSAGE_FORMAT, course.getDisplayName()));
        }

        return course;
    }

    private Enrollment requireEnrollment(Account teacher, long courseId, String studentId) throws ValidationException {
        return requireEnrollment(requireOwnCourse(teacher, courseId), studentId);
    }

    private Enrollment requireEnrollment(Course course, String studentId) throws ValidationException {
        return enrollmentRepository.find(course.getId(), studentId)
            .orElseThrow(() -> new ValidationException(String.format(STUDENT_NOT_ENROLLED_MESSAGE_FORMAT, studentId)));
    }

    private Student findOrRegisterStudent(String studentId, String typedName) throws ValidationException {
        Optional<Student> existingStudent = studentRepository.findById(studentId);
        if (existingStudent.isPresent()) {
            Student student = existingStudent.get();
            if (!typedName.isEmpty() && !typedName.equalsIgnoreCase(student.getName())) {
                throw new ValidationException(String.format(NAME_MISMATCH_MESSAGE_FORMAT, student.getStudentId(), student.getName()));
            }

            return student;
        }

        if (typedName.isEmpty()) {
            throw new ValidationException(String.format(NEW_STUDENT_NAME_REQUIRED_MESSAGE_FORMAT, studentId));
        }

        Student student = new Student(studentId, InputValidator.requireText(typedName, ValidationRule.PERSON_NAME, STUDENT_NAME_FIELD));
        studentRepository.insert(student);
        return student;
    }
}
