package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class User {
    private final StringProperty role = new SimpleStringProperty();
    private final StringProperty accountState = new SimpleStringProperty();
    private final IntegerProperty failedAttempts = new SimpleIntegerProperty();
    private final IntegerProperty userID = new SimpleIntegerProperty();
    private final StringProperty fio = new SimpleStringProperty();
    private final StringProperty email = new SimpleStringProperty();
    private final StringProperty phone = new SimpleStringProperty();
    private final StringProperty registrationDate = new SimpleStringProperty();
    private final StringProperty passwordHash = new SimpleStringProperty();

    public User() {}

    public User(int userID, String fio, String email, String phone, String registrationDate) {
        setUserID(userID); setFio(fio); setEmail(email);
        setPhone(phone); setRegistrationDate(registrationDate);
    }

    // Конструктор с паролем (для создания нового пользователя)
    public User(int userID, String fio, String email, String phone,
                String registrationDate, String passwordHash) {
        setUserID(userID); setFio(fio); setEmail(email);
        setPhone(phone); setRegistrationDate(registrationDate);
        setPasswordHash(passwordHash);
    }

    public int getUserID() { return userID.get(); }
    public void setUserID(int v) { userID.set(v); }
    public IntegerProperty userIDProperty() { return userID; }

    public String getFio() { return fio.get(); }
    public void setFio(String v) { fio.set(v); }
    public StringProperty fioProperty() { return fio; }

    public String getEmail() { return email.get(); }
    public void setEmail(String v) { email.set(v); }
    public StringProperty emailProperty() { return email; }

    public String getPhone() { return phone.get(); }
    public void setPhone(String v) { phone.set(v); }
    public StringProperty phoneProperty() { return phone; }

    public String getRegistrationDate() { return registrationDate.get(); }
    public void setRegistrationDate(String v) { registrationDate.set(v); }
    public StringProperty registrationDateProperty() { return registrationDate; }

    public String getPasswordHash() { return passwordHash.get(); }
    public void setPasswordHash(String v) { passwordHash.set(v); }
    public StringProperty passwordHashProperty() { return passwordHash; }

    public String getRole() { return role.get(); }
    public void setRole(String v) { role.set(v); }
    public StringProperty roleProperty() { return role; }

    public String getAccountState() { return accountState.get(); }
    public void setAccountState(String v) { accountState.set(v); }
    public StringProperty accountStateProperty() { return accountState; }

    public int getFailedAttempts() { return failedAttempts.get(); }
    public void setFailedAttempts(int v) { failedAttempts.set(v); }
    public IntegerProperty failedAttemptsProperty() { return failedAttempts; }
}
