package com.spendwise.config;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Component("money")
public class Money {
    public String format(BigDecimal value) {
        String amount = value.abs().setScale(2,RoundingMode.HALF_UP).toPlainString();
        StringBuilder result = new StringBuilder(amount);
        for (int i=amount.length()-6;i>0;i-=2) result.insert(i,',');
        return (value.signum()<0 ? "-₹" : "₹") + result;
    }
}
