package ru.up.pustobaev.exception;

/**
 * Ошибка слоя доступа к данным. Оборачивает SQLException и содержит
 * понятное пользователю сообщение (без технических подробностей).
 */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String userMessage;

    public DataAccessException(String userMessage, Throwable cause) {
        super(userMessage + (cause != null ? ": " + cause.getMessage() : ""), cause);
        this.userMessage = userMessage;
    }

    public String getUserMessage() {
        return userMessage;
    }
}
