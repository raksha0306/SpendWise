package com.spendwise;

import com.spendwise.dto.Forms.*;
import com.spendwise.entity.*;
import com.spendwise.repository.*;
import com.spendwise.service.*;
import com.spendwise.exception.Missing;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:spendwise_test;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=YEAR,MONTH",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa","spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username="one@example.org")
class WorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired Ledger ledger;
    @Autowired Accounts accounts;
    @Autowired AccountRepository users;
    @Autowired CategoryRepository categories;
    @Autowired Reports reports;
    @Autowired PasswordEncoder encoder;
    Registration first = new Registration("First","ONE@example.org","test-only-password");
    YearMonth period = YearMonth.of(2025,5);
    Long food, salary;

    @BeforeEach void seed() {
        accounts.register(first);
        food = category("Food");
        salary = category("Salary");
    }

    Long category(String name) {
        return ledger.categories().stream().filter(c->c.name.equals(name)).findFirst().orElseThrow().id;
    }

    Payment payment(Long id, String amount) {
        return new Payment("Tea","Cafe",new BigDecimal(amount),Kind.EXPENSE,id,period.atDay(1));
    }

    @Test void registration() {
        assertEquals(12,ledger.categories().size());
        assertTrue(encoder.matches(first.password(),ledger.owner().passwordHash));
        assertThrows(IllegalArgumentException.class,()->accounts.register(first));
    }

    @Test void crud() {
        Row row = ledger.save(null,payment(food,"10.10"));
        ledger.save(row.id(),payment(food,"12.20"));
        assertEquals(new BigDecimal("12.20"),ledger.get(row.id()).amount());
        ledger.delete(row.id());
        assertThrows(Missing.class,()->ledger.get(row.id()));
    }

    @Test void totalsAndMonthlyFilters() {
        ledger.save(null,new Payment("Pay",null,new BigDecimal("150.25"),Kind.INCOME,salary,period.atEndOfMonth()));
        ledger.save(null,payment(food,"10.10"));
        ledger.save(null,new Payment("Past",null,BigDecimal.ONE,Kind.EXPENSE,food,period.atDay(1).minusDays(1)));
        var s=reports.summary(period);
        assertEquals(new BigDecimal("140.15"),s.net());
        assertEquals(new BigDecimal("139.15"),s.balance());
        assertEquals(2,reports.rows(period).size());
        assertEquals(1,ledger.search(new Filter("caf",Kind.EXPENSE,food,period.atDay(1),
                period.atEndOfMonth(),"amount","asc",0)).getTotalElements());
    }

    @Test void categoryRules() {
        assertThrows(IllegalArgumentException.class,()->ledger.save(null,payment(salary,"15")));
        assertThrows(IllegalArgumentException.class,()->ledger.saveLabel(null,new Label(" food ",Kind.EXPENSE)));
        ledger.save(null,payment(food,"10"));
        assertThrows(IllegalArgumentException.class,()->ledger.deleteLabel(food));
    }

    @Test void budgets() {
        assertTrue(reports.summary(period).budgets().isEmpty());
        ledger.saveLimit(null,new Limit(null,new BigDecimal("100"),5,2025));
        ledger.saveLimit(null,new Limit(food,new BigDecimal("50"),5,2025));
        ledger.save(null,payment(food,"45"));
        var limits=reports.summary(period).budgets();
        assertEquals(2,limits.size());
        assertTrue(limits.stream().anyMatch(b->"Approaching budget limit".equals(b.status())));
        assertTrue(limits.stream().anyMatch(b->"Within budget".equals(b.status())));
        assertThrows(IllegalArgumentException.class,()->ledger.saveLimit(null,new Limit(food,BigDecimal.TEN,5,2025)));
    }

    @Test void csvEscapes() {
        ledger.save(null,new Payment("=1+2","a,\"b\"\nc",BigDecimal.ONE,Kind.EXPENSE,food,period.atDay(1)));
        String csv=reports.csv(period);
        assertTrue(csv.contains("\"'=1+2\""));
        assertTrue(csv.contains("\"a,\"\"b\"\"\nc\""));
    }

    @Test void unauthorized() throws Exception {
        mvc.perform(get("/api/transactions").with(anonymous())).andExpect(status().isUnauthorized());
        mvc.perform(get("/").with(anonymous())).andExpect(status().is3xxRedirection());
        mvc.perform(delete("/api/transactions/1")).andExpect(status().isForbidden());
    }

    @Test void invalidInput() throws Exception {
        for (String amount : new String[]{"0","-2","1.234"}) {
            String json = """
                {"title":"Tea","amount":%s,"categoryId":%d,"type":"EXPENSE","transactionDate":"2025-05-01"}
                """.formatted(amount,food);
            mvc.perform(post("/api/transactions").with(csrf()).contentType("application/json").content(json))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
        }
        mvc.perform(get("/api/transactions/no")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/transactions/-1")).andExpect(status().isNotFound());
    }

    @Test void isolation() throws Exception {
        accounts.register(new Registration("Second","two@example.org","test-only-password"));
        Row r=ledger.save(null,payment(food,"100"));
        ledger.saveLimit(null,new Limit(null,BigDecimal.TEN,5,2025));
        Long limit=reports.summary(period).budgets().get(0).id();
        var other=user("two@example.org");
        String path="/api/transactions/"+r.id();
        mvc.perform(get(path).with(other)).andExpect(status().isNotFound());
        mvc.perform(delete(path).with(other).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/categories/"+food+"/delete").with(other).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/budgets/"+limit+"/delete").param("month","2025-05").with(other).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/reports.csv?month=2025-05").with(other))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Tea"))));
        mvc.perform(post("/transactions").with(other).with(csrf()).param("title","Attack").param("amount","10")
                .param("categoryId",food.toString()).param("type","EXPENSE").param("transactionDate","2025-05-01"))
                .andExpect(status().isNotFound());
    }
}
