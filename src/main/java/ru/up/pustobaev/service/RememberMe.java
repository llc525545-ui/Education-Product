package ru.up.pustobaev.service;

import java.util.prefs.Preferences;

public class RememberMe {
    private static final Preferences PREFS =
            Preferences.userRoot().node("ru/up/pustobaev/threeDPrinterService");
    private static final String KEY_USER_ID = "rememberUserId";
    private static final String KEY_TOKEN   = "rememberToken";

    public static void save(int userId, String token) {
        PREFS.putInt(KEY_USER_ID, userId);
        PREFS.put(KEY_TOKEN, token);
    }

    public static void clear() {
        PREFS.remove(KEY_USER_ID);
        PREFS.remove(KEY_TOKEN);
    }

    public static int getUserId() {
        return PREFS.getInt(KEY_USER_ID, -1); // -1 = ничего не сохранено
    }

    public static String getToken() {
        return PREFS.get(KEY_TOKEN, null);
    }
}