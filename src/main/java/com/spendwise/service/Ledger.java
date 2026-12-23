package com.spendwise.service;

import com.spendwise.entity.*;
import com.spendwise.repository.*;
import com.spendwise.dto.Forms.*;
import com.spendwise.exception.Missing;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.*;
import java.math.*;
import org.springframework.data.domain.*;
import com.spendwise.dto.Forms.Limit;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.persistence.criteria.Predicate;

@Service
@Transactional
public class Ledger {
    private final AccountRepository users;
    private final EntryRepository entries;
    private final CategoryRepository categories;
    private final BudgetRepository budgets;

    public Ledger(AccountRepository users, EntryRepository entries, CategoryRepository categories, BudgetRepository budgets) {
        this.users = users;
        this.entries = entries;
        this.categories = categories;
        this.budgets = budgets;
    }

    public Account owner() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return users.findByEmail(email).orElseThrow(Missing::new);
    }

    public List<Category> categories() {
        return categories.findByUserIdOrderByTypeAscNameAsc(owner().id);
    }

    private Category category(Long id) {
        return categories.findByIdAndUserId(id,owner().id).orElseThrow(Missing::new);
    }

    private boolean inUse(Long id) {
        return entries.existsByCategoryId(id) || budgets.existsByCategoryId(id);
    }

    public void saveLabel(Long id, Label form) {
        Category c = id == null ? new Category() : category(id);
        if (id != null && c.type != form.type() && inUse(id))
            throw new IllegalArgumentException("Cannot change the type of a category in use.");
        String name = form.name().strip();
        c.user = owner();
        if (categories.existsByUserIdAndTypeAndNameIgnoreCaseAndIdNot(c.user.id,form.type(),name,id == null ? 0L : id))
            throw new IllegalArgumentException("That category already exists.");
        c.type = form.type();
        c.name = name;
        categories.save(c);
    }

    public void deleteLabel(Long id) {
        Category c = category(id);
        if (inUse(id)) throw new IllegalArgumentException("Remove or reassign linked transactions and budgets first.");
        categories.delete(c);
    }

    private Entry entry(Long id) {
        return entries.findByIdAndUserId(id,owner().id).orElseThrow(Missing::new);
    }

    public Row get(Long id) { return Row.from(entry(id)); }

    public Row save(Long id, Payment form) {
        Entry e = id == null ? new Entry() : entry(id);
        Category c = category(form.categoryId());
        if (c.type != form.type()) throw new IllegalArgumentException("Choose a category matching the transaction type.");
        if (form.transactionDate().getYear() < 1000 || form.transactionDate().getYear() > 9999)
            throw new IllegalArgumentException("Use a year from 1000 to 9999.");
        e.user = owner();
        e.category = c;
        e.title = form.title().strip();
        e.description = form.description();
        e.amount = form.amount();
        e.type = form.type();
        e.transactionDate = form.transactionDate();
        return Row.from(entries.save(e));
    }

    public void delete(Long id) { entries.delete(entry(id)); }

    public Page<Row> search(Filter f) {
        if (f.from()!=null && f.to()!=null && f.from().isAfter(f.to()))
            throw new IllegalArgumentException("Start date must precede the end date.");
        Long uid = owner().id;
        int page = f.page()==null ? 0 : f.page();
        if (page<0 || page>1000000) throw new IllegalArgumentException("Invalid page.");
        String field = "amount".equals(f.sort()) ? "amount" : "transactionDate";
        Sort.Direction dir = "asc".equals(f.direction()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var request = PageRequest.of(page,15,Sort.by(dir,field,"id"));
        return entries.findAll((root,query,cb) -> {
            List<Predicate> rules = new ArrayList<>();
            rules.add(cb.equal(root.get("user").get("id"),uid));
            if (f.categoryId()!=null) rules.add(cb.equal(root.get("category").get("id"),f.categoryId()));
            if (f.type()!=null) rules.add(cb.equal(root.get("type"),f.type()));
            if (f.from()!=null) rules.add(cb.greaterThanOrEqualTo(root.get("transactionDate"),f.from()));
            if (f.to()!=null) rules.add(cb.lessThanOrEqualTo(root.get("transactionDate"),f.to()));
            if (f.q()!=null && !f.q().isBlank()) {
                String term = "%" + f.q().strip().toLowerCase(Locale.ROOT)
                        .replace("!","!!").replace("%","!%").replace("_","!_") + "%";
                rules.add(cb.or(cb.like(cb.lower(root.get("title")),term,'!'),
                                cb.like(cb.lower(root.get("description")),term,'!')));
            }
            return cb.and(rules.toArray(Predicate[]::new));
        },request).map(Row::from);
    }

    private Budget budget(Long id) {
        return budgets.findByIdAndUserId(id,owner().id).orElseThrow(Missing::new);
    }

    public void saveLimit(Long id, Limit form) {
        Budget b = id == null ? new Budget() : budget(id);
        Category c = form.categoryId()==null ? null : category(form.categoryId());
        if (c!=null && c.type!=Kind.EXPENSE) throw new IllegalArgumentException("Budgets require expense categories.");
        b.user = owner();
        for (Budget existing : budgets.findByUserIdAndBudgetYearAndBudgetMonth(b.user.id,form.year(),form.month())) {
            Long scope = existing.category == null ? null : existing.category.id;
            if (!existing.id.equals(id) && Objects.equals(scope,form.categoryId()))
                throw new IllegalArgumentException("A matching budget exists. Edit its amount below.");
        }
        b.category = c;
        b.amount = form.amount();
        b.budgetYear = form.year();
        b.budgetMonth = form.month();
        budgets.save(b);
    }

    public void deleteLimit(Long id) { budgets.delete(budget(id)); }
}
