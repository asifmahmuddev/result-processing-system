package com.result.model;

import com.result.security.HashedSecret;
import org.junit.Test;

import java.util.Optional;

import static com.result.support.TestData.date;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class AccountTest {

    private static final HashedSecret SECRET = HashedSecret.fromEncoded("c2FsdA==", "aGFzaA==");
    private static final Profile PROFILE = new Profile("Ruth Hale", date("12-06-1971"), Gender.FEMALE, "ruth.hale@example.com", null);

    private static Account account(Role role, Position position) {
        return new Account("rhale", role, PROFILE, position, SECRET, SecurityQuestion.BIRTH_CITY, SECRET);
    }

    @Test
    public void aTeacherHasAPosition() {
        Account teacher = account(Role.TEACHER, Position.PROFESSOR);

        assertFalse(teacher.isAdmin());
        assertEquals(Optional.of(Position.PROFESSOR), teacher.getPosition());
        assertEquals("Ruth Hale (rhale)", teacher.getDisplayName());
        assertEquals("Ruth Hale", teacher.getName());
    }

    @Test
    public void theAdminHasNoPosition() {
        Account admin = account(Role.ADMIN, null);

        assertTrue(admin.isAdmin());
        assertEquals(Optional.empty(), admin.getPosition());
    }

    @Test(expected = IllegalArgumentException.class)
    public void aTeacherWithoutAPositionIsRefused() {
        account(Role.TEACHER, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void anAdminWithAPositionIsRefused() {
        account(Role.ADMIN, Position.LECTURER);
    }

    @Test
    public void aNewProfileGivesANewAccount() {
        Account teacher = account(Role.TEACHER, Position.LECTURER);
        Profile newProfile = new Profile("Ruth Hale-Moss", date("12-06-1971"), Gender.FEMALE, null, "+1 555 0101");

        Account changed = teacher.withProfile(newProfile, Position.SENIOR_LECTURER);

        assertEquals("Ruth Hale", teacher.getName());
        assertEquals("Ruth Hale-Moss", changed.getName());
        assertEquals(Optional.of(Position.SENIOR_LECTURER), changed.getPosition());
        assertSame(teacher.getPassword(), changed.getPassword());
        assertEquals(teacher.getSecurityQuestion(), changed.getSecurityQuestion());
    }
}
