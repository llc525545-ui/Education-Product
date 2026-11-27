package ru.up.pustobaev.service;

import ru.up.pustobaev.exception.ValidationException;

import java.util.regex.Pattern;

/** Проверка пользовательского ввода (общая для форм входа, регистрации и админки). */
public final class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9][0-9 ()-]{9,17}$");
    public static final int MIN_PASSWORD = 6;

    private Validator() { }

    public static boolean isEmail(String s) {
        return s != null && s.length() <= 100 && EMAIL.matcher(s.trim()).matches();
    }

    public static boolean isPhone(String s) {
        return s != null && PHONE.matcher(s.trim()).matches();
    }

    /** Пароль: не короче 6 символов, есть буква и цифра. */
    public static boolean isStrongPassword(String s) {
        return s != null && s.length() >= MIN_PASSWORD
                && s.chars().anyMatch(Character::isLetter)
                && s.chars().anyMatch(Character::isDigit);
    }

    public static String requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Заполните поле «" + field + "».");
        }
        return value.trim();
    }

    /** Целое число в диапазоне [min; max]. */
    public static int parseInt(String value, String field, int min, int max) {
        String v = requireNotBlank(value, field);
        int n;
        try {
            n = Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new ValidationException("Поле «" + field + "» должно быть целым числом.");
        }
        if (n < min || n > max) {
            throw new ValidationException("Поле «" + field + "»: допустимо от " + min + " до " + max + ".");
        }
        return n;
    }
}
