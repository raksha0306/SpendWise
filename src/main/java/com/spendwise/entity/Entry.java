package com.spendwise.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "transactions")
public class Entry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false)
    public Account user;
    @ManyToOne(optional = false)
    public Category category;
    @Column(precision = 19, scale = 2)
    public java.math.BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(10)")
    public Kind type;
    public String title;
    public String description;
    public java.time.LocalDate transactionDate;
    public java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
}
