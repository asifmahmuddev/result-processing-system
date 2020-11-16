package com.result.repository;

import com.result.model.Account;
import com.result.model.Gender;
import com.result.model.Position;
import com.result.model.Profile;
import com.result.model.Role;
import com.result.model.SecurityQuestion;
import com.result.security.HashedSecret;

import java.util.List;
import java.util.Optional;

/**
 * Account IDs are not case-sensitive.
 */
public final class AccountRepository extends JdbcRepository {

    private static final RowMapper<Account> ACCOUNT_MAPPER = row -> {
        String position = row.getString("position");
        Profile profile = new Profile(
            row.getString("name"),
            readDate(row, "date_of_birth"),
            Gender.valueOf(row.getString("gender")),
            row.getString("email"),
            row.getString("phone")
        );
        return new Account(
            row.getString("account_id"),
            Role.valueOf(row.getString("role")),
            profile,
            position == null ? null : Position.valueOf(position),
            HashedSecret.fromEncoded(row.getString("password_salt"), row.getString("password_hash")),
            SecurityQuestion.valueOf(row.getString("security_question")),
            HashedSecret.fromEncoded(row.getString("answer_salt"), row.getString("answer_hash"))
        );
    };

    public AccountRepository(Database database) {
        super(database);
    }

    public Optional<Account> findById(String accountId) {
        return queryFirst("SELECT * FROM account WHERE account_id = ?", ACCOUNT_MAPPER, accountId);
    }

    public boolean existsById(String accountId) {
        return exists("SELECT 1 FROM account WHERE account_id = ?", accountId);
    }

    public boolean existsWithRole(Role role) {
        return exists("SELECT 1 FROM account WHERE role = ?", role);
    }

    public List<Account> findByRole(Role role) {
        return query("SELECT * FROM account WHERE role = ? ORDER BY name, account_id", ACCOUNT_MAPPER, role);
    }

    public void insert(Account account) {
        Profile profile = account.getProfile();
        executeUpdate(
            "INSERT INTO account (account_id, role, name, date_of_birth, gender, email, phone, position, password_salt, password_hash,"
                + " security_question, answer_salt, answer_hash) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            account.getAccountId(),
            account.getRole(),
            profile.getName(),
            profile.getDateOfBirth(),
            profile.getGender(),
            profile.getEmail().orElse(null),
            profile.getPhone().orElse(null),
            account.getPosition().orElse(null),
            account.getPassword().getEncodedSalt(),
            account.getPassword().getEncodedHash(),
            account.getSecurityQuestion(),
            account.getSecurityAnswer().getEncodedSalt(),
            account.getSecurityAnswer().getEncodedHash()
        );
    }

    /**
     * Saves the profile and position of the account.
     */
    public void updateProfile(Account account) {
        Profile profile = account.getProfile();
        executeUpdate(
            "UPDATE account SET name = ?, date_of_birth = ?, gender = ?, email = ?, phone = ?, position = ? WHERE account_id = ?",
            profile.getName(),
            profile.getDateOfBirth(),
            profile.getGender(),
            profile.getEmail().orElse(null),
            profile.getPhone().orElse(null),
            account.getPosition().orElse(null),
            account.getAccountId()
        );
    }

    public void updatePassword(String accountId, HashedSecret password) {
        executeUpdate(
            "UPDATE account SET password_salt = ?, password_hash = ? WHERE account_id = ?",
            password.getEncodedSalt(),
            password.getEncodedHash(),
            accountId
        );
    }

    public void updateSecurityQuestion(String accountId, SecurityQuestion securityQuestion, HashedSecret securityAnswer) {
        executeUpdate(
            "UPDATE account SET security_question = ?, answer_salt = ?, answer_hash = ? WHERE account_id = ?",
            securityQuestion,
            securityAnswer.getEncodedSalt(),
            securityAnswer.getEncodedHash(),
            accountId
        );
    }

    public void delete(String accountId) {
        executeUpdate("DELETE FROM account WHERE account_id = ?", accountId);
    }
}
