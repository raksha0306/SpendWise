package com.spendwise;

import com.spendwise.entity.*;
import com.spendwise.service.*;
import com.spendwise.dto.Forms.*;
import com.spendwise.repository.*;
import com.spendwise.config.Money;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RulesTest {
    @ParameterizedTest
    @CsvSource({"79.99,Within budget","80,Approaching budget limit","100,Approaching budget limit","100.01,Budget exceeded"})
    void thresholds(String spent, String status) {
        Budget budget = new Budget();
        budget.amount = new BigDecimal("100");
        var result = Reports.progress(budget,new BigDecimal(spent));
        assertEquals(status,result.status());
        assertEquals(0,result.percent().compareTo(new BigDecimal(spent)));
    }

    @Test void zeroLimit() {
        Budget b = new Budget();
        b.amount = BigDecimal.ZERO;
        assertNull(Reports.progress(b,BigDecimal.ZERO).percent());
        assertEquals("Budget exceeded",Reports.progress(b,BigDecimal.ONE).status());
    }

    @Test void duplicateEmailDoesNotWrite() {
        var users=mock(AccountRepository.class);
        when(users.findByEmail("a@example.org")).thenReturn(Optional.of(new Account()));
        Accounts service=new Accounts(users,null,null);
        assertThrows(IllegalArgumentException.class,()->service.register(new Registration("A","A@example.org","passphrase")));
        verify(users,never()).save(any());
    }

    @Test void currency() {
        assertEquals("-₹12,34,567.89",new Money().format(new BigDecimal("-1234567.89")));
    }
}
