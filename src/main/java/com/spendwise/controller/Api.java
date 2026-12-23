package com.spendwise.controller;

import com.spendwise.service.*;
import com.spendwise.dto.Forms.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.time.*;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
@RequestMapping("/api")
public class Api {
    private final Ledger ledger;
    private final Reports reports;

    public Api(Ledger ledger, Reports reports) {
        this.ledger = ledger;
        this.reports = reports;
    }

    @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token) {
        return Map.of("token",token.getToken(),"header",token.getHeaderName());
    }

    @GetMapping("/categories") Object categories() {
        return ledger.categories().stream().map(c -> Map.of("id",c.id,"name",c.name,"type",c.type)).toList();
    }

    @GetMapping("/transactions") Object list(@ModelAttribute Filter filter) {
        var result = ledger.search(filter);
        return Map.of("items",result.getContent(),"page",result.getNumber(),"total",result.getTotalElements());
    }

    @GetMapping("/transactions/{id}") Row get(@PathVariable Long id) { return ledger.get(id); }

    @PostMapping("/transactions") @ResponseStatus(HttpStatus.CREATED)
    Row create(@Valid @RequestBody Payment form) { return ledger.save(null,form); }

    @PutMapping("/transactions/{id}")
    Row update(@PathVariable Long id,@Valid @RequestBody Payment form) { return ledger.save(id,form); }

    @DeleteMapping("/transactions/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) { ledger.delete(id); }

    @GetMapping("/dashboard/summary")
    Reports.Summary summary(@RequestParam(required=false) String month) {
        return reports.summary(Pages.period(month));
    }
}
