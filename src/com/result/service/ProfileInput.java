package com.result.service;

import com.result.model.Gender;
import com.result.model.Position;

public final class ProfileInput {

    private final String name;
    private final String dateOfBirth;
    private final Gender gender;
    private final String email;
    private final String phone;
    private final Position position;

    public ProfileInput(String name, String dateOfBirth, Gender gender, String email, String phone, Position position) {
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.email = email;
        this.phone = phone;
        this.position = position;
    }

    public String getName() {
        return name;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public Gender getGender() {
        return gender;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Position getPosition() {
        return position;
    }
}
