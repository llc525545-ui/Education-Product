package ru.up.pustobaev.ui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;

/** Переключение экранов приложения (одна реализация вместо копий в каждом контроллере). */
public final class Navigator {
    public static final String LOGIN = "/ru/up/pustobaev/login-view.fxml";
    public static final String REGISTER = "/ru/up/pustobaev/register-view.fxml";
    public static final String ADMIN = "/ru/up/pustobaev/main-view.fxml";
    public static final String USER = "/ru/up/pustobaev/user-view.fxml";

    private Navigator() { }

    public static void show(Stage stage, String fxml, String title, double w, double h, boolean maximized)
            throws IOException {
        FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(fxml));
        Parent root = loader.load();
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(Ui.CSS);
        stage.setTitle(title);
        if (stage.getIcons().isEmpty()) {
            try (InputStream icon = Navigator.class.getResourceAsStream("/ru/up/pustobaev/icon.png")) {
                if (icon != null) {
                    stage.getIcons().add(new Image(icon));
                }
            }
        }
        stage.setMaximized(false);
        stage.setScene(scene);
        stage.setResizable(maximized);
        stage.setMinWidth(maximized ? 1100 : w);
        stage.setMinHeight(maximized ? 680 : h);
        if (maximized) {
            stage.setMaximized(true);
        } else {
            stage.centerOnScreen();
        }
        stage.show();
    }

    public static void toLogin(Stage stage) throws IOException {
        show(stage, LOGIN, "3D Print Service — Вход", 460, 600, false);
    }

    public static void toRegister(Stage stage) throws IOException {
        show(stage, REGISTER, "3D Print Service — Регистрация", 460, 760, false);
    }

    public static void toWorkspace(Stage stage, boolean admin) throws IOException {
        if (admin) {
            show(stage, ADMIN, "3D Print Service — Администрирование", 1280, 780, true);
        } else {
            show(stage, USER, "3D Print Service — Личный кабинет", 1280, 780, true);
        }
    }
}
