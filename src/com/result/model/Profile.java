package com.result.model;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;
import java.util.Optional;

public final class Profile {

    private final String name;
    private final LocalDate dateOfBirth;
    private final Gender gender;
    private final String email;
    private final String phone;

    public Profile(String name, LocalDate dateOfBirth, Gender gender, String email, String phone) {
        this.name = Objects.requireNonNull(name, "name");
        this.dateOfBirth = Objects.requireNonNull(dateOfBirth, "dateOfBirth");
        this.gender = Objects.requireNonNull(gender, "gender");
        this.email = email;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public Optional<String> getEmail() {
        return Optional.ofNullable(email);
    }

    public Optional<String> getPhone() {
        return Optional.ofNullable(phone);
    }

    public int getAge(LocalDate today) {
        return Period.between(dateOfBirth, today).getYears();
    }
}
