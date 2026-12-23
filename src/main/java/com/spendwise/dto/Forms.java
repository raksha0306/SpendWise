package com.spendwise.dto;

import com.spendwise.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class Forms {
    public record Registration(@NotBlank @Size(max=100) String fullName,
            @Email @NotBlank @Size(max=190) String email,
            @NotBlank @Size(min=8,max=72) String password) {}

    public record Payment(@NotBlank @Size(max=100) String title, @Size(max=500) String description,
            @NotNull @Positive @Digits(integer=17,fraction=2) BigDecimal amount,
            @NotNull Kind type, @Positive @NotNull Long categoryId, @NotNull LocalDate transactionDate) {}

    public record Label(@NotBlank @Size(max=60) String name, @NotNull Kind type) {}

    public record Limit(@Positive Long categoryId, @NotNull @Positive @Digits(integer=17,fraction=2) BigDecimal amount,
            @Min(1) @Max(12) int month, @Min(1000) @Max(9999) int year) {}

    public record Row(Long id, String title, String description, BigDecimal amount, Kind type,
                      Long categoryId, String category, LocalDate transactionDate) {
        public static Row from(Entry e) {
            return new Row(e.id,e.title,e.description,e.amount,e.type,e.category.id,e.category.name,e.transactionDate);
        }
    }

    public record Filter(String q, Kind type, Long categoryId, LocalDate from, LocalDate to,
                         String sort, String direction, Integer page) {}
}
