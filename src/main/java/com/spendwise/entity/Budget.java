package com.spendwise.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "budgets")
public class Budget {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false)
    public Account user;
    @ManyToOne(optional = true)
    public Category category;
    @Column(precision = 19, scale = 2)
    public java.math.BigDecimal amount;
    public int budgetMonth;
    public int budgetYear;
    public java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
}
