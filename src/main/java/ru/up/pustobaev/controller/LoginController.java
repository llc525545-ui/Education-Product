package ru.up.pustobaev.controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.exception.DataAccessException;
import ru.up.pustobaev.service.AuthService;
import ru.up.pustobaev.service.RememberMe;
import ru.up.pustobaev.service.SessionManager;
import ru.up.pustobaev.ui.Navigator;
import ru.up.pustobaev.ui.Ui;

import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginController {
    private static final Logger LOG = Logger.getLogger(LoginController.class.getName());

    @FXML private TextField txtLogin;
    @FXML private CheckBox chkRemember;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;
    @FXML private Button btnLogin;

    private final UserDAO userDAO = new UserDAO();
    private final AuthService authService = new AuthService(userDAO);

    @FXML
    private void handleLogin() {
        String email = txtLogin.getText() == null ? "" : txtLogin.getText().trim();
        // пароль больше не обрезается trim(): пробелы могут быть частью пароля
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();
        if (email.isEmpty() || password.isEmpty()) {
            lblError.setText("Введите Email и пароль.");
            return;
        }
        lblError.setText("");
        btnLogin.setDisable(true);
        btnLogin.setText("Проверка…");

        // обращение к БД и BCrypt выполняются в фоне, чтобы окно не «замирало»
        Task<AuthService.AuthResult> task = new Task<>() {
            @Override
            protected AuthService.AuthResult call() {
                return authService.authenticate(email, password);
            }
        };
        task.setOnSucceeded(e -> onAuthResult(task.getValue()));
        task.setOnFailed(e -> {
            resetButton();
            Throwable ex = task.getException();
            LOG.log(Level.SEVERE, "Ошибка входа", ex);
            lblError.setText(ex instanceof DataAccessException dae
                    ? "Нет связи с базой данных. Проверьте, что PostgreSQL запущен."
                    : "Ошибка входа: " + ex.getMessage());
        });
        Thread t = new Thread(task, "login-task");
        t.setDaemon(true);
        t.start();
    }

    private void onAuthResult(AuthService.AuthResult r) {
        resetButton();
        if (r.status() != AuthService.Status.OK) {
            lblError.setText(r.message());
            txtPassword.clear();
            return;
        }
        SessionManager.setCurrentUser(r.user().getEmail(), r.user().getFio(), r.user().getUserId(), r.user().getRole());
        Ui.run("Открытие рабочего окна", () -> {
            if (chkRemember.isSelected()) {
                String token = UUID.randomUUID().toString();
                userDAO.saveRememberToken(r.user().getUserId(), token);
                RememberMe.save(r.user().getUserId(), token);
            }
            Navigator.toWorkspace((Stage) txtLogin.getScene().getWindow(), SessionManager.isAdmin());
        });
    }

    private void resetButton() {
        btnLogin.setDisable(false);
        btnLogin.setText("Войти");
    }

    @FXML
    private void openRegisterWindow() {
        Ui.run("Открытие регистрации", () -> Navigator.toRegister((Stage) txtLogin.getScene().getWindow()));
    }
}
