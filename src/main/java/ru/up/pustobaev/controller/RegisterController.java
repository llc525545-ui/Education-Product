package ru.up.pustobaev.controller;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.Duration;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.exception.DataAccessException;
import ru.up.pustobaev.model.User;
import ru.up.pustobaev.service.AppConfig;
import ru.up.pustobaev.service.EmailService;
import ru.up.pustobaev.service.Validator;
import ru.up.pustobaev.ui.Navigator;
import ru.up.pustobaev.ui.Ui;

import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RegisterController {
    private static final Logger LOG = Logger.getLogger(RegisterController.class.getName());
    private static final int CODE_TTL_MIN = 10;

    @FXML private TextField txtFio;
    @FXML private TextField txtEmail;
    @FXML private TextField txtPhone;
    @FXML private PasswordField txtPassword;
    @FXML private PasswordField txtPasswordConfirm;
    @FXML private TextField txtCode;
    @FXML private Button btnSendCode;
    @FXML private Button btnRegister;
    @FXML private Label lblError;
    @FXML private Label lblSuccess;

    private String generatedCode;
    private String codeEmail;
    private LocalDateTime codeExpiry;
    private final UserDAO userDAO = new UserDAO();

    @FXML
    private void handleSendCode() {
        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        if (!Validator.isEmail(email)) {
            showError("Введите корректный Email.");
            return;
        }
        try {
            if (userDAO.existsByEmail(email)) {
                showError("Пользователь с таким Email уже зарегистрирован.");
                return;
            }
        } catch (DataAccessException e) {
            showError(e.getUserMessage());
            return;
        }
        // ИСПРАВЛЕНО: раньше здесь объявлялась локальная переменная String generatedCode,
        // которая скрывала поле класса — поле оставалось null и регистрация была невозможна.
        generatedCode = EmailService.generateCode();
        codeEmail = email;
        codeExpiry = LocalDateTime.now().plusMinutes(CODE_TTL_MIN);

        if (!AppConfig.getBool("mail.enabled", false)) {
            LOG.info("Демо-режим почты: код подтверждения показан на экране для " + email);
            txtCode.setDisable(false);
            showSuccess("Демо-режим (почта не настроена): ваш код " + generatedCode);
            return;
        }
        btnSendCode.setDisable(true);
        btnSendCode.setText("…");
        final String code = generatedCode;
        Thread t = new Thread(() -> {
            try {
                EmailService.sendConfirmationCode(email, code);
                Platform.runLater(() -> {
                    showSuccess("Код отправлен на " + email + " (действует " + CODE_TTL_MIN + " мин)");
                    txtCode.setDisable(false);
                    btnSendCode.setText("Ещё раз");
                    btnSendCode.setDisable(false);
                });
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Ошибка отправки письма на " + email, e);
                Platform.runLater(() -> {
                    showError("Не удалось отправить письмо: " + e.getMessage());
                    btnSendCode.setText("Код");
                    btnSendCode.setDisable(false);
                });
            }
        }, "mail-sender");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void handleRegister() {
        String fio = txtFio.getText() == null ? "" : txtFio.getText().trim();
        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        String phone = txtPhone.getText() == null ? "" : txtPhone.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();
        String confirm = txtPasswordConfirm.getText() == null ? "" : txtPasswordConfirm.getText();
        String code = txtCode.getText() == null ? "" : txtCode.getText().trim();

        if (fio.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || code.isEmpty()) {
            showError("Заполните все поля.");
            return;
        }
        if (!Validator.isEmail(email)) {
            showError("Введите корректный Email.");
            return;
        }
        if (!Validator.isPhone(phone)) {
            showError("Введите телефон в формате +7 999 000 00 00.");
            return;
        }
        if (!password.equals(confirm)) {
            showError("Пароли не совпадают.");
            return;
        }
        if (!Validator.isStrongPassword(password)) {
            showError("Пароль: не менее " + Validator.MIN_PASSWORD + " символов, буквы и цифры.");
            return;
        }
        if (generatedCode == null) {
            showError("Сначала получите код подтверждения.");
            return;
        }
        if (!email.equalsIgnoreCase(codeEmail)) {
            showError("Email изменён после отправки кода. Запросите код заново.");
            return;
        }
        if (LocalDateTime.now().isAfter(codeExpiry)) {
            showError("Код устарел. Запросите новый.");
            return;
        }
        if (!code.equals(generatedCode)) {
            showError("Неверный код подтверждения.");
            return;
        }
        boolean ok = Ui.run("Регистрация", () -> {
            User u = new User(0, fio, email, phone, "");
            u.setPasswordHash(password); // UserDAO.add() хэширует пароль BCrypt
            u.setRole("User");
            userDAO.add(u);
        });
        if (!ok) {
            return;
        }
        generatedCode = null;
        btnRegister.setDisable(true);
        showSuccess("Регистрация успешна! Сейчас откроется окно входа…");
        PauseTransition pause = new PauseTransition(Duration.seconds(1.5));
        pause.setOnFinished(e -> Platform.runLater(this::openLoginWindow));
        pause.play();
    }

    @FXML
    private void openLoginWindow() {
        Ui.run("Переход ко входу", () -> Navigator.toLogin((Stage) txtEmail.getScene().getWindow()));
    }

    private void showError(String msg) {
        lblError.setText(msg);
        lblSuccess.setText("");
    }

    private void showSuccess(String msg) {
        lblSuccess.setText(msg);
        lblError.setText("");
    }
}
