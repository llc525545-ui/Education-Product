package ru.up.pustobaev.service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Система логирования приложения на базе java.util.logging.
 * Журнал пишется в logs/app-0.log (ротация: 5 файлов по 1 МБ) и в консоль.
 * Формат строки: 2026-12-10 14:05:31.204 [SEVERE] [JavaFX Application Thread] UserDAO — сообщение
 */
public final class AppLogger {
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static boolean initialized;

    private AppLogger() { }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        Logger root = Logger.getLogger("");
        for (Handler h : root.getHandlers()) {
            root.removeHandler(h);
        }
        Level level = parseLevel(AppConfig.get("log.level", "INFO"));
        root.setLevel(level);

        Formatter fmt = new LineFormatter();
        ConsoleHandler console = new ConsoleHandler();
        console.setFormatter(fmt);
        console.setLevel(level);
        root.addHandler(console);

        try {
            File dir = new File(AppConfig.get("log.dir", "logs"));
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("Не удалось создать каталог " + dir.getAbsolutePath());
            }
            FileHandler file = new FileHandler(dir.getPath() + "/app-%g.log", 1_048_576, 5, true);
            file.setEncoding("UTF-8");
            file.setFormatter(fmt);
            file.setLevel(level);
            root.addHandler(file);
        } catch (IOException e) {
            root.log(Level.WARNING, "Файловый журнал недоступен, логирование только в консоль", e);
        }
        initialized = true;
        Logger.getLogger(AppLogger.class.getName()).info("Логирование инициализировано, уровень " + level);
    }

    static Level parseLevel(String s) {
        try {
            return Level.parse(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return Level.INFO;
        }
    }

    /** Однострочный формат записи журнала (+ стек исключения). */
    static final class LineFormatter extends Formatter {
        @Override
        public String format(LogRecord r) {
            StringBuilder sb = new StringBuilder();
            String logger = r.getLoggerName() == null ? "" : r.getLoggerName();
            int dot = logger.lastIndexOf('.');
            sb.append(LocalDateTime.now().format(TS))
              .append(" [").append(r.getLevel().getName()).append("] [")
              .append(Thread.currentThread().getName()).append("] ")
              .append(dot >= 0 ? logger.substring(dot + 1) : logger)
              .append(" — ").append(formatMessage(r)).append(System.lineSeparator());
            if (r.getThrown() != null) {
                Throwable t = r.getThrown();
                sb.append("    ").append(t).append(System.lineSeparator());
                for (StackTraceElement el : t.getStackTrace()) {
                    sb.append("        at ").append(el).append(System.lineSeparator());
                }
                Throwable cause = t.getCause();
                while (cause != null) {
                    sb.append("    Caused by: ").append(cause).append(System.lineSeparator());
                    cause = cause.getCause();
                }
            }
            return sb.toString();
        }
    }
}
