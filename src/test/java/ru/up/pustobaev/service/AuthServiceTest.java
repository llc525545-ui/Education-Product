package ru.up.pustobaev.service;

import org.junit.Test;
import ru.up.pustobaev.model.AuthUser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AuthServiceTest {
    private final AuthUser user = new AuthUser(2, "Иванов Иван Иванович", "user@3dprint.local", "User");

    @Test
    public void logForgingIsNeutralized() {
        String forged = "nobody@x.ru\n2026-11-27 [INFO] AuthService — Успешный вход: admin@3dprint.local";
        String safe = AuthService.forLog(forged);
        assertFalse(safe.contains("\n"));
        assertTrue(safe.startsWith("nobody@x.ru?"));
        assertEquals("null", AuthService.forLog(null));
    }

    @Test
    public void okWhenPasswordMatches() {
        AuthService.AuthResult r = AuthService.decide("OK", true, null, user);
        assertEquals(AuthService.Status.OK, r.status());
        assertEquals(2, r.user().getUserId());
    }

    @Test
    public void wrongPasswordGivesGenericMessage() {
        AuthService.AuthResult r = AuthService.decide("OK", false, null, null);
        assertEquals(AuthService.Status.WRONG_CREDENTIALS, r.status());
        // одно сообщение для «нет пользователя» и «неверный пароль» — не раскрываем, какие Email существуют
        assertEquals(AuthService.decide("NOT_FOUND", false, null, null).message(), r.message());
    }

    @Test
    public void lockedAccountIsRejectedEvenWithCorrectPassword() {
        AuthService.AuthResult r = AuthService.decide("LOCKED", true, "14:35", user);
        assertEquals(AuthService.Status.LOCKED, r.status());
        assertNull(r.user());
        assertTrue(r.message().contains("14:35"));
    }

    @Test
    public void blockedAccountIsRejected() {
        assertEquals(AuthService.Status.BLOCKED, AuthService.decide("BLOCKED", true, null, user).status());
    }

    @Test
    public void corruptedHashDoesNotThrow() {
        assertFalse(AuthService.checkPassword("user123", "not-a-bcrypt-hash"));
        assertFalse(AuthService.checkPassword("user123", null));
    }

    @Test
    public void tokenHashIsStable() {
        assertEquals(64, TokenHasher.sha256("abc").length());
        assertEquals(TokenHasher.sha256("abc"), TokenHasher.sha256("abc"));
    }
}
