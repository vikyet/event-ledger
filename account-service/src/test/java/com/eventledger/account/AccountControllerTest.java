package com.eventledger.account;

import com.eventledger.account.model.Account;
import com.eventledger.account.repo.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountRepository repo;

    @Test
    void testBalanceCalculation() throws Exception {
        Account acct = new Account();
        acct.setAccountId("acct-test");
        acct.setBalance(BigDecimal.valueOf(200));
        repo.save(acct);

        mockMvc.perform(get("/accounts/acct-test/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("200.0"));
    }

    @Test
    void testUnknownAccountReturns404() throws Exception {
        mockMvc.perform(get("/accounts/nonexistent/balance"))
                .andExpect(status().isNotFound());
    }
}
