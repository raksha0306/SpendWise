package com.spendwise.controller;

import com.spendwise.service.*;
import com.spendwise.dto.Forms.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

@Controller
public class Pages {
    private final Accounts accounts;
    private final Ledger ledger;
    private final Reports reports;

    public Pages(Accounts accounts, Ledger ledger, Reports reports) {
        this.accounts = accounts;
        this.ledger = ledger;
        this.reports = reports;
    }

    static YearMonth period(String month) {
        if (month==null || month.isBlank()) return YearMonth.now(ZoneId.of("Asia/Kolkata"));
        if (!month.matches("[1-9][0-9]{3}-(0[1-9]|1[0-2])"))
            throw new IllegalArgumentException("Choose a valid month in YYYY-MM format.");
        return YearMonth.parse(month);
    }

    @GetMapping("/login") String login() { return "login"; }
    @GetMapping("/register") String register() { return "register"; }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute Registration form) {
        accounts.register(form);
        return "redirect:/login?registered";
    }

    @GetMapping({"/","/dashboard","/reports","/budgets"})
    String overview(@RequestParam(required=false) String month, Model model, jakarta.servlet.http.HttpServletRequest request) {
        YearMonth date = period(month);
        model.addAttribute("s",reports.summary(date));
        model.addAttribute("date",date);
        model.addAttribute("path",request.getRequestURI());
        if ("/reports".equals(request.getRequestURI())) {
            model.addAttribute("rows",reports.rows(date));
            return "reports";
        }
        if ("/budgets".equals(request.getRequestURI())) {
            model.addAttribute("categories",ledger.categories());
            return "budgets";
        }
        return "dashboard";
    }

    @GetMapping("/reports.csv")
    ResponseEntity<String> csv(@RequestParam(required=false) String month) {
        var date = period(month);
        return ResponseEntity.ok().header("Content-Disposition","attachment; filename=spendwise-"+date+".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(reports.csv(date));
    }

    @GetMapping("/transactions")
    String history(@ModelAttribute("filter") Filter filter, Model model) {
        model.addAttribute("categories",ledger.categories());
        model.addAttribute("result",ledger.search(filter));
        return "transactions";
    }

    @GetMapping({"/transactions/new","/transactions/{id}/edit"})
    String form(@PathVariable(required=false) Long id, Model model) {
        model.addAttribute("categories",ledger.categories());
        model.addAttribute("row",id==null ? null : ledger.get(id));
        model.addAttribute("today",LocalDate.now(ZoneId.of("Asia/Kolkata")));
        return "form";
    }

    @PostMapping({"/transactions","/transactions/{id}"})
    String save(@PathVariable(required=false) Long id, @Valid @ModelAttribute Payment payment) {
        ledger.save(id,payment);
        return "redirect:/transactions";
    }

    @PostMapping("/transactions/{id}/delete")
    String remove(@PathVariable Long id) {
        ledger.delete(id);
        return "redirect:/transactions";
    }

    @GetMapping("/categories")
    String labels(Model model) {
        model.addAttribute("categories",ledger.categories());
        return "categories";
    }

    @PostMapping({"/categories","/categories/{id}"})
    String label(@PathVariable(required=false) Long id,@Valid @ModelAttribute Label label) {
        ledger.saveLabel(id,label);
        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/delete")
    String removeLabel(@PathVariable Long id) {
        ledger.deleteLabel(id);
        return "redirect:/categories";
    }

    @PostMapping({"/budgets","/budgets/{id}"})
    String limit(@PathVariable(required=false) Long id,@Valid @ModelAttribute Limit limit) {
        ledger.saveLimit(id,limit);
        return "redirect:/budgets?month="+YearMonth.of(limit.year(),limit.month());
    }

    @PostMapping("/budgets/{id}/delete")
    String removeLimit(@PathVariable Long id,@RequestParam String month) {
        var period = period(month);
        ledger.deleteLimit(id);
        return "redirect:/budgets?month="+period;
    }
}
