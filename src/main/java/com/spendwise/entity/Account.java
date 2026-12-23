package com.spendwise.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String fullName;
    public String email;
    public String passwordHash;
    public java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
}
