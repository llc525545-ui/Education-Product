package ru.up.pustobaev;

/**
 * Лаунчер для запуска из jar/exe без module-path.
 * Обходит проверку JavaFX компонентов при старте.
 */
public class Launcher {
    public static void main(String[] args) {
        MainApp.main(args);
    }
}