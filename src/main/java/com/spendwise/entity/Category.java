package com.spendwise.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false)
    public Account user;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(10)")
    public Kind type;
    public String name;
}
