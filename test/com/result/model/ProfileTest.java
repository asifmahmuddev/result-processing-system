package com.result.model;

import org.junit.Test;

import java.util.Optional;

import static com.result.support.TestData.date;
import static org.junit.Assert.assertEquals;

public class ProfileTest {

    private static final Profile PROFILE = new Profile("Paul Kerr", date("23-09-1975"), Gender.MALE, null, "+1 555 0100");

    @Test
    public void theAgeCountsWholeYears() {
        assertEquals(43, PROFILE.getAge(date("22-09-2019")));
        assertEquals(44, PROFILE.getAge(date("23-09-2019")));
    }

    @Test
    public void emailAndPhoneAreOptional() {
        assertEquals(Optional.empty(), PROFILE.getEmail());
        assertEquals(Optional.of("+1 555 0100"), PROFILE.getPhone());
        assertEquals(Gender.MALE, PROFILE.getGender());
        assertEquals("Male", Gender.MALE.toString());
    }
}
