package com.berberapp.entity;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    private String phone;

    @Column(nullable = false)
    private String role = "CUSTOMER";

    // ==========================================
    // ACCOUNT MANAGEMENT
    // ==========================================

    @Column(
            name = "active",
            nullable = false,
            columnDefinition = "boolean default true")
    private boolean active = true;

    @Column(
            name = "password_change_required",
            nullable = false,
            columnDefinition = "boolean default false")
    private boolean passwordChangeRequired = false;

    // ==========================================
    // TOKEN VERSION
    // ==========================================

    @JsonIgnore
    @Column(
            name = "token_version",
            nullable = false,
            columnDefinition = "bigint default 0")
    private long tokenVersion = 0L;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public User() {
    }

    // ==========================================
    // TOKEN MANAGEMENT
    // ==========================================

    public void incrementTokenVersion() {

        this.tokenVersion =
                Math.incrementExact(this.tokenVersion);
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public void setPasswordChangeRequired(
            boolean passwordChangeRequired) {

        this.passwordChangeRequired =
                passwordChangeRequired;
    }

    public long getTokenVersion() {
        return tokenVersion;
    }
}