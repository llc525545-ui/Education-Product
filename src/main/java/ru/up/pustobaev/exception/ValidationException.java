package ru.up.pustobaev.exception;

/** Ошибка проверки введённых пользователем данных. */
public class ValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public ValidationException(String message) {
        super(message);
    }
}
