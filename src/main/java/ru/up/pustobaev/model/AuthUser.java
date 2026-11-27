package ru.up.pustobaev.model;

public class AuthUser {
    private final int userId;
    private final String fio;
    private final String email;
    private final String role;

    public AuthUser(int userId, String fio, String email, String role) {
        this.userId = userId;
        this.fio = fio;
        this.email = email;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getFio() { return fio; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
}