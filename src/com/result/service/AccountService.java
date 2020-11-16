package com.result.service;

import com.result.config.ValidationRule;
import com.result.exception.ValidationException;
import com.result.model.Account;
import com.result.model.Position;
import com.result.model.Profile;
import com.result.model.Role;
import com.result.model.SecurityQuestion;
import com.result.repository.AccountRepository;
import com.result.repository.CourseRepository;
import com.result.repository.Database;
import com.result.security.HashedSecret;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class AccountService {

    private static final String ACCOUNT_ID_FIELD = "User ID";
    private static final String ANSWER_FIELD = "Answer";
    private static final String POSITION_CHOICE = "position";
    private static final String SECURITY_QUESTION_CHOICE = "security question";

    private static final String ACCOUNT_ID_TAKEN_MESSAGE_FORMAT = "User ID %s is already taken.";
    private static final String ADMIN_EXISTS_MESSAGE = "The admin account has already been set up.";
    private static final String ADMIN_ONLY_MESSAGE = "Only the admin can manage teacher accounts.";
    private static final String NOT_OWN_PROFILE_MESSAGE = "You can change only your own profile.";
    private static final String ACCOUNT_NOT_FOUND_MESSAGE = "The account no longer exists.";
    private static final String TEACHER_NOT_FOUND_MESSAGE_FORMAT = "No teacher has the ID %s.";
    private static final String WRONG_PASSWORD_MESSAGE = "The current password is incorrect.";
    private static final String SUCCESSOR_REQUIRED_MESSAGE_FORMAT = "%s has %d course(s). Choose a teacher to take them over.";
    private static final String SAME_TEACHER_MESSAGE = "The courses must go to a different teacher.";
    private static final String RECOVERY_FAILED_MESSAGE = "The user ID, security question, and answer do not match.";

    private final Database database;
    private final AccountRepository accountRepository;
    private final CourseRepository courseRepository;

    public AccountService(Database database, AccountRepository accountRepository, CourseRepository courseRepository) {
        this.database = Objects.requireNonNull(database, "database");
        this.accountRepository = Objects.requireNonNull(accountRepository, "accountRepository");
        this.courseRepository = Objects.requireNonNull(courseRepository, "courseRepository");
    }

    public boolean needsAdminSetup() {
        return !accountRepository.existsWithRole(Role.ADMIN);
    }

    public Account setUpAdmin(String adminId, ProfileInput profile, String password, String confirmPassword, SecurityQuestion securityQuestion,
        String answer) throws ValidationException {
        Account admin = readNewAccount(adminId, Role.ADMIN, profile, password, confirmPassword, securityQuestion, answer);
        return database.callInTransaction(() -> {
            if (!needsAdminSetup()) {
                throw new ValidationException(ADMIN_EXISTS_MESSAGE);
            }

            return insertAccount(admin);
        });
    }

    public Account createTeacher(Account admin, String teacherId, ProfileInput profile, String password, String confirmPassword,
        SecurityQuestion securityQuestion, String answer) throws ValidationException {
        requireAdmin(admin);
        Account teacher = readNewAccount(teacherId, Role.TEACHER, profile, password, confirmPassword, securityQuestion, answer);
        return database.callInTransaction(() -> insertAccount(teacher));
    }

    /**
     * Returns the account when the ID and password match. The ID is not case-sensitive.
     */
    public Optional<Account> logIn(String accountId, String password) {
        String trimmedAccountId = InputValidator.trim(accountId);
        if (trimmedAccountId.isEmpty() || password == null || password.isEmpty()) {
            return Optional.empty();
        }

        return accountRepository.findById(trimmedAccountId).filter(account -> account.getPassword().matches(password.toCharArray()));
    }

    /**
     * Returns every teacher account, ordered by name.
     */
    public List<Account> getTeachers(Account admin) throws ValidationException {
        requireAdmin(admin);
        return accountRepository.findByRole(Role.TEACHER);
    }

    /**
     * Returns each teacher's number of courses, keyed by teacher ID; teachers without courses are left out.
     */
    public Map<String, Integer> getCourseCountsByTeacher() {
        return courseRepository.countByTeacher();
    }

    /**
     * Saves new profile details. Users change their own; the admin can also change a teacher's, including the position.
     */
    public Account updateProfile(Account editor, String accountId, ProfileInput input) throws ValidationException {
        Profile profile = InputValidator.parseProfile(input);
        return database.callInTransaction(() -> {
            Account account = requireAccount(accountId);
            boolean ownAccount = account.getAccountId().equalsIgnoreCase(editor.getAccountId());
            boolean adminEditingTeacher = editor.isAdmin() && account.getRole() == Role.TEACHER;
            if (!ownAccount && !adminEditingTeacher) {
                throw new ValidationException(NOT_OWN_PROFILE_MESSAGE);
            }

            Position position = adminEditingTeacher
                ? InputValidator.requireChoice(input.getPosition(), POSITION_CHOICE)
                : account.getPosition().orElse(null);
            Account updatedAccount = account.withProfile(profile, position);
            accountRepository.updateProfile(updatedAccount);
            return updatedAccount;
        });
    }

    public void changePassword(Account account, String currentPassword, String password, String confirmPassword) throws ValidationException {
        String validPassword = InputValidator.requireNewPassword(password, confirmPassword);
        database.runInTransaction(() -> {
            requireCurrentPassword(account, currentPassword);
            accountRepository.updatePassword(account.getAccountId(), HashedSecret.of(validPassword.toCharArray()));
        });
    }

    public void changeSecurityQuestion(Account account, String currentPassword, SecurityQuestion securityQuestion, String answer)
        throws ValidationException {
        HashedSecret hashedAnswer = readSecurityAnswer(securityQuestion, answer);
        database.runInTransaction(() -> {
            requireCurrentPassword(account, currentPassword);
            accountRepository.updateSecurityQuestion(account.getAccountId(), securityQuestion, hashedAnswer);
        });
    }

    public void resetTeacherPassword(Account admin, String teacherId, String password, String confirmPassword) throws ValidationException {
        requireAdmin(admin);
        String validPassword = InputValidator.requireNewPassword(password, confirmPassword);
        database.runInTransaction(() -> {
            Account teacher = requireTeacher(teacherId);
            accountRepository.updatePassword(teacher.getAccountId(), HashedSecret.of(validPassword.toCharArray()));
        });
    }

    public void resetTeacherSecurityQuestion(Account admin, String teacherId, SecurityQuestion securityQuestion, String answer)
        throws ValidationException {
        requireAdmin(admin);
        HashedSecret hashedAnswer = readSecurityAnswer(securityQuestion, answer);
        database.runInTransaction(() -> {
            Account teacher = requireTeacher(teacherId);
            accountRepository.updateSecurityQuestion(teacher.getAccountId(), securityQuestion, hashedAnswer);
        });
    }

    /**
     * Deletes a teacher account. A teacher with courses needs a successor, who takes them over with all their marks.
     */
    public void deleteTeacher(Account admin, String teacherId, String successorId) throws ValidationException {
        requireAdmin(admin);
        database.runInTransaction(() -> {
            Account teacher = requireTeacher(teacherId);
            int courseCount = courseRepository.countByTeacher().getOrDefault(teacher.getAccountId(), 0);
            if (courseCount > 0) {
                if (InputValidator.trim(successorId).isEmpty()) {
                    throw new ValidationException(String.format(SUCCESSOR_REQUIRED_MESSAGE_FORMAT, teacher.getName(), courseCount));
                }

                Account successor = requireTeacher(successorId);
                if (successor.getAccountId().equalsIgnoreCase(teacher.getAccountId())) {
                    throw new ValidationException(SAME_TEACHER_MESSAGE);
                }

                courseRepository.moveToTeacher(teacher.getAccountId(), successor.getAccountId());
            }

            accountRepository.delete(teacher.getAccountId());
        });
    }

    /**
     * Checks the security question and answer of a user who forgot the password. A wrong ID, question, or answer gives the same message, so a
     * failed attempt does not reveal which user IDs exist.
     */
    public PasswordRecovery verifyRecovery(String accountId, SecurityQuestion securityQuestion, String answer) throws ValidationException {
        String trimmedAccountId = InputValidator.requireNotBlank(accountId, ACCOUNT_ID_FIELD);
        InputValidator.requireChoice(securityQuestion, SECURITY_QUESTION_CHOICE);
        String normalizedAnswer = InputValidator.normalizeAnswer(InputValidator.requireNotBlank(answer, ANSWER_FIELD));

        Account account = accountRepository.findById(trimmedAccountId)
            .filter(candidate -> candidate.getSecurityQuestion() == securityQuestion)
            .filter(candidate -> candidate.getSecurityAnswer().matches(normalizedAnswer.toCharArray()))
            .orElseThrow(() -> new ValidationException(RECOVERY_FAILED_MESSAGE));
        return new PasswordRecovery(account.getAccountId());
    }

    public void resetPassword(PasswordRecovery recovery, String password, String confirmPassword) throws ValidationException {
        Objects.requireNonNull(recovery, "recovery");
        String validPassword = InputValidator.requireNewPassword(password, confirmPassword);
        database.runInTransaction(() -> {
            Account account = requireAccount(recovery.getAccountId());
            accountRepository.updatePassword(account.getAccountId(), HashedSecret.of(validPassword.toCharArray()));
        });
    }

    private Account readNewAccount(String accountId, Role role, ProfileInput profileInput, String password, String confirmPassword,
        SecurityQuestion securityQuestion, String answer) throws ValidationException {
        String validAccountId = InputValidator.requireText(accountId, ValidationRule.ACCOUNT_ID, ACCOUNT_ID_FIELD);
        Profile profile = InputValidator.parseProfile(profileInput);
        Position position = role == Role.TEACHER ? InputValidator.requireChoice(profileInput.getPosition(), POSITION_CHOICE) : null;
        String validPassword = InputValidator.requireNewPassword(password, confirmPassword);
        HashedSecret hashedAnswer = readSecurityAnswer(securityQuestion, answer);
        return new Account(validAccountId, role, profile, position, HashedSecret.of(validPassword.toCharArray()), securityQuestion, hashedAnswer);
    }

    private static HashedSecret readSecurityAnswer(SecurityQuestion securityQuestion, String answer) throws ValidationException {
        InputValidator.requireChoice(securityQuestion, SECURITY_QUESTION_CHOICE);
        String validAnswer = InputValidator.requireText(answer, ValidationRule.SECURITY_ANSWER, ANSWER_FIELD);
        return HashedSecret.of(InputValidator.normalizeAnswer(validAnswer).toCharArray());
    }

    private Account insertAccount(Account account) throws ValidationException {
        if (accountRepository.existsById(account.getAccountId())) {
            throw new ValidationException(String.format(ACCOUNT_ID_TAKEN_MESSAGE_FORMAT, account.getAccountId()));
        }

        accountRepository.insert(account);
        return account;
    }

    private static void requireAdmin(Account account) throws ValidationException {
        if (account == null || !account.isAdmin()) {
            throw new ValidationException(ADMIN_ONLY_MESSAGE);
        }
    }

    private Account requireAccount(String accountId) throws ValidationException {
        return accountRepository.findById(InputValidator.trim(accountId)).orElseThrow(() -> new ValidationException(ACCOUNT_NOT_FOUND_MESSAGE));
    }

    private Account requireTeacher(String teacherId) throws ValidationException {
        return accountRepository.findById(InputValidator.trim(teacherId))
            .filter(account -> account.getRole() == Role.TEACHER)
            .orElseThrow(() -> new ValidationException(String.format(TEACHER_NOT_FOUND_MESSAGE_FORMAT, teacherId)));
    }

    /**
     * Checks the password against the stored account, not the copy the caller holds, which may be out of date.
     */
    private void requireCurrentPassword(Account account, String currentPassword) throws ValidationException {
        Account storedAccount = requireAccount(account.getAccountId());
        if (currentPassword == null || !storedAccount.getPassword().matches(currentPassword.toCharArray())) {
            throw new ValidationException(WRONG_PASSWORD_MESSAGE);
        }
    }
}
