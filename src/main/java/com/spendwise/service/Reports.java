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

@Service
@Transactional(readOnly=true)
public class Reports {
    private final Ledger ledger;
    private final EntryRepository entries;
    private final BudgetRepository budgets;

    public Reports(Ledger ledger, EntryRepository entries, BudgetRepository budgets) {
        this.ledger = ledger;
        this.entries = entries;
        this.budgets = budgets;
    }

    public record Progress(Long id, Long categoryId, String name, BigDecimal amount, BigDecimal spent,
                           BigDecimal remaining, BigDecimal percent, String status) {}
    public record Point(String month, BigDecimal income, BigDecimal expenses) {}
    public record Summary(String period, BigDecimal income, BigDecimal expenses, BigDecimal net,
                          BigDecimal balance, Map<String,BigDecimal> spending, List<Progress> budgets,
                          List<Point> history, List<Row> recent) {}

    public static Progress progress(Budget b, BigDecimal spent) {
        BigDecimal percent = b.amount.signum()==0 ? null :
                spent.movePointRight(2).divide(b.amount,2,RoundingMode.HALF_UP);
        String status = spent.compareTo(b.amount)>0 ? "Budget exceeded" :
                b.amount.signum()==0 ? "No budget" :
                spent.compareTo(b.amount.multiply(new BigDecimal("0.80")))>=0 ?
                "Approaching budget limit" : "Within budget";
        return new Progress(b.id,b.category==null?null:b.category.id,b.category==null?"Overall":b.category.name,
                b.amount,spent,b.amount.subtract(spent),percent,status);
    }

    public List<Row> rows(YearMonth month) {
        return entries.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescIdDesc(
                ledger.owner().id,month.atDay(1),month.atEndOfMonth()).stream().map(Row::from).toList();
    }

    public Summary summary(YearMonth month) {
        Long uid = ledger.owner().id;
        BigDecimal balance = entries.total(uid,Kind.INCOME).subtract(entries.total(uid,Kind.EXPENSE));
        Map<String,BigDecimal> spending = new HashMap<>();
        List<Point> history = new ArrayList<>();
        List<Row> selected = List.of();
        for (int i=5;i>=0;i--) {
            YearMonth period = month.minusMonths(i);
            List<Row> records = period.getYear()<1000 ? List.of() : rows(period);
            BigDecimal income = BigDecimal.ZERO, expenses = BigDecimal.ZERO;
            for (Row row : records) {
                if (row.type()==Kind.INCOME) income = income.add(row.amount());
                else {
                    expenses = expenses.add(row.amount());
                    if (i==0) spending.merge(row.category(),row.amount(),BigDecimal::add);
                }
            }
            history.add(new Point(period.toString(),income,expenses));
            if (i==0) selected = records;
        }
        Point now = history.get(5);
        Map<String,BigDecimal> ranked = new LinkedHashMap<>();
        spending.entrySet().stream().sorted(Map.Entry.<String,BigDecimal>comparingByValue().reversed())
                .forEach(pair -> ranked.put(pair.getKey(),pair.getValue()));
        var limits = budgets.findByUserIdAndBudgetYearAndBudgetMonth(uid,month.getYear(),month.getMonthValue())
                .stream().map(b -> progress(b,b.category==null ? now.expenses() :
                        ranked.getOrDefault(b.category.name,BigDecimal.ZERO))).toList();
        return new Summary(month.toString(),now.income(),now.expenses(),now.income().subtract(now.expenses()),
                balance,ranked,limits,history,selected.stream().limit(5).toList());
    }

    private static String quote(String value) {
        if (value==null) value="";
        if (value.matches("(?s)^[\\p{Z}\\p{C}]*[=+@\\-＝＋－＠].*") || value.matches("(?s)^[\\t\\r\\n].*"))
            value = "'" + value;
        return "\"" + value.replace("\"","\"\"") + "\"";
    }

    public String csv(YearMonth month) {
        StringBuilder result = new StringBuilder("Date,Type,Category,Title,Description,Amount (INR)\r\n");
        for (Row r : rows(month)) {
            result.append(String.join(",",r.transactionDate().toString(),r.type().name(),quote(r.category()),
                    quote(r.title()),quote(r.description()),r.amount().toPlainString())).append("\r\n");
        }
        return result.toString();
    }
}
