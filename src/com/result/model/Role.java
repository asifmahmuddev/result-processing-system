package com.result.model;

/**
 * The admin manages the teacher accounts and the course catalog; teachers manage their own courses and marks.
 */
public enum Role {

    ADMIN("Admin"),
    TEACHER("Teacher");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
