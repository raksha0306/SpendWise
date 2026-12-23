package com.spendwise.service;

import com.spendwise.entity.*;
import com.spendwise.repository.*;
import com.spendwise.dto.Forms.Registration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class Accounts {
    private final AccountRepository users;
    private final CategoryRepository categories;
    private final PasswordEncoder encoder;

    public Accounts(AccountRepository users, CategoryRepository categories, PasswordEncoder encoder) {
        this.users = users;
        this.categories = categories;
        this.encoder = encoder;
    }

    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public void register(Registration form) {
        Account user = new Account();
        user.email = normalize(form.email());
        if (users.findByEmail(user.email).isPresent())
            throw new IllegalArgumentException("Email already registered.");
        if (form.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Password exceeds 72 UTF-8 bytes.");
        user.fullName = form.fullName().strip();
        user.passwordHash = encoder.encode(form.password());
        users.save(user);
        defaults(user, Kind.INCOME, "Salary","Stipend","Freelance","Other");
        defaults(user, Kind.EXPENSE, "Food","Housing","Transport","Shopping","Education","Entertainment","Healthcare","Other");
    }

    private void defaults(Account user, Kind type, String... names) {
        for (String name : names) {
            Category c = new Category();
            c.user = user;
            c.name = name;
            c.type = type;
            categories.save(c);
        }
    }
}
