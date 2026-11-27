package ru.up.pustobaev.service;

import org.junit.Test;
import ru.up.pustobaev.exception.ValidationException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ValidatorTest {

    @Test
    public void validEmails() {
        assertTrue(Validator.isEmail("user@3dprint.local"));
        assertTrue(Validator.isEmail("ivan.petrov+test@mail.ru"));
    }

    @Test
    public void invalidEmails() {
        assertFalse(Validator.isEmail("user@"));
        assertFalse(Validator.isEmail("user.mail.ru"));
        assertFalse(Validator.isEmail("' OR '1'='1"));
        assertFalse(Validator.isEmail(null));
    }

    @Test
    public void phones() {
        assertTrue(Validator.isPhone("+7 999 000 00 00"));
        assertTrue(Validator.isPhone("89001112233"));
        assertFalse(Validator.isPhone("12345"));
        assertFalse(Validator.isPhone("телефон"));
    }

    @Test
    public void passwordStrength() {
        assertTrue(Validator.isStrongPassword("user123"));
        assertFalse(Validator.isStrongPassword("12345678"));
        assertFalse(Validator.isStrongPassword("abc1"));
    }

    @Test
    public void parseIntInRange() {
        assertEquals(52, Validator.parseInt(" 52 ", "Вес", 1, 1000));
    }

    @Test(expected = ValidationException.class)
    public void parseIntRejectsText() {
        Validator.parseInt("пятьдесят", "Вес", 1, 1000);
    }

    @Test(expected = ValidationException.class)
    public void parseIntRejectsOutOfRange() {
        Validator.parseInt("0", "Вес", 1, 1000);
    }
}
