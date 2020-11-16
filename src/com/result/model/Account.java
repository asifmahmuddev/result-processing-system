package com.result.model;

import com.result.security.HashedSecret;

import java.util.Objects;
import java.util.Optional;

public final class Account {

    private final String accountId;
    private final Role role;
    private final Profile profile;
    private final Position position;
    private final HashedSecret password;
    private final SecurityQuestion securityQuestion;
    private final HashedSecret securityAnswer;

    public Account(String accountId, Role role, Profile profile, Position position, HashedSecret password, SecurityQuestion securityQuestion,
        HashedSecret securityAnswer) {
        if ((role == Role.TEACHER) != (position != null)) {
            throw new IllegalArgumentException("A teacher needs a position, and the admin has none");
        }

        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.role = Objects.requireNonNull(role, "role");
        this.profile = Objects.requireNonNull(profile, "profile");
        this.position = position;
        this.password = Objects.requireNonNull(password, "password");
        this.securityQuestion = Objects.requireNonNull(securityQuestion, "securityQuestion");
        this.securityAnswer = Objects.requireNonNull(securityAnswer, "securityAnswer");
    }

    public String getAccountId() {
        return accountId;
    }

    public Role getRole() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public Profile getProfile() {
        return profile;
    }

    public String getName() {
        return profile.getName();
    }

    /**
     * Returns the teacher's position, which is empty for the admin.
     */
    public Optional<Position> getPosition() {
        return Optional.ofNullable(position);
    }

    public HashedSecret getPassword() {
        return password;
    }

    public SecurityQuestion getSecurityQuestion() {
        return securityQuestion;
    }

    public HashedSecret getSecurityAnswer() {
        return securityAnswer;
    }

    public String getDisplayName() {
        return getName() + " (" + accountId + ")";
    }

    public Account withProfile(Profile newProfile, Position newPosition) {
        return new Account(accountId, role, newProfile, newPosition, password, securityQuestion, securityAnswer);
    }
}
