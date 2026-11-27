package ru.up.pustobaev.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Настройки приложения.
 * Сначала читаются значения по умолчанию из ресурса config.default.properties,
 * затем они переопределяются файлом config.properties рядом с программой (если он есть).
 */
public final class AppConfig {
    private static final Logger LOG = Logger.getLogger(AppConfig.class.getName());
    private static final Properties P = new Properties();

    static {
        try (InputStream in = AppConfig.class.getResourceAsStream("/config.default.properties")) {
            if (in != null) {
                P.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Не удалось прочитать config.default.properties", e);
        }
        File external = new File("config.properties");
        if (external.exists()) {
            try (InputStream in = new FileInputStream(external)) {
                Properties ext = new Properties();
                ext.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                // Блокнот Windows сохраняет «UTF-8 с BOM»: без удаления BOM первый ключ файла
                // (обычно db.url) читался как "﻿db.url" и молча игнорировался
                for (String k : ext.stringPropertyNames()) {
                    P.setProperty(k.replace("﻿", ""), ext.getProperty(k));
                }
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Не удалось прочитать config.properties, используются значения по умолчанию", e);
            }
        }
    }

    private AppConfig() { }

    public static String get(String key) {
        return P.getProperty(key);
    }

    public static String get(String key, String def) {
        String v = P.getProperty(key);
        return v == null || v.isBlank() ? def : v.trim();
    }

    public static int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static boolean getBool(String key, boolean def) {
        return Boolean.parseBoolean(get(key, String.valueOf(def)));
    }

    /** Для тестов: подменить значение настройки. */
    static void override(String key, String value) {
        P.setProperty(key, value);
    }
}
