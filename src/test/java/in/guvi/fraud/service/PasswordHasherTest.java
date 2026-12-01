package in.guvi.fraud.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void hashAndVerifyWithUniqueSalts() {
        String h1 = PasswordHasher.hash("secret123");
        String h2 = PasswordHasher.hash("secret123");

        assertNotEquals(h1, h2, "Each hash should use a fresh random salt");
        assertTrue(PasswordHasher.verify("secret123", h1));
        assertTrue(PasswordHasher.verify("secret123", h2));
        assertFalse(PasswordHasher.verify("wrongpass", h1));
    }

    @Test
    void rejectsMalformedStoredHashesAndEmptyPassword() {
        assertFalse(PasswordHasher.verify("user123", null));
        assertFalse(PasswordHasher.verify("user123", "not-a-valid-hash"));
        assertFalse(PasswordHasher.verify("user123", "10:bad:format"));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(""));
    }
}
