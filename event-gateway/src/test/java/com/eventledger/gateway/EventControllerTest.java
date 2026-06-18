package com.eventledger.gateway;

import com.eventledger.gateway.model.Event;
import com.eventledger.gateway.repo.EventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository repo;

    @Test
    void testIdempotency() throws Exception {
        Event e = new Event();
        e.setEventId("evt-123");
        e.setAccountId("acct-1");
        e.setType("CREDIT");
        e.setAmount(100);
        e.setCurrency("USD");
        e.setEventTimestamp(Instant.now());
        repo.save(e);

        // First submission
        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content("{\"eventId\":\"evt-123\",\"accountId\":\"acct-1\",\"type\":\"CREDIT\",\"amount\":100,\"currency\":\"USD\",\"eventTimestamp\":\"" + Instant.now().toString() + "\"}"))
                .andExpect(status().isOk());

        // Second submission should not duplicate
        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content("{\"eventId\":\"evt-123\",\"accountId\":\"acct-1\",\"type\":\"CREDIT\",\"amount\":100,\"currency\":\"USD\",\"eventTimestamp\":\"" + Instant.now().toString() + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void testOutOfOrderListing() throws Exception {
        Event e1 = new Event();
        e1.setEventId("evt-1");
        e1.setAccountId("acct-2");
        e1.setType("CREDIT");
        e1.setAmount(50);
        e1.setCurrency("USD");
        e1.setEventTimestamp(Instant.parse("2026-05-15T14:00:00Z"));
        repo.save(e1);

        Event e2 = new Event();
        e2.setEventId("evt-2");
        e2.setAccountId("acct-2");
        e2.setType("DEBIT");
        e2.setAmount(20);
        e2.setCurrency("USD");
        e2.setEventTimestamp(Instant.parse("2026-05-15T13:00:00Z"));
        repo.save(e2);

        mockMvc.perform(get("/events?account=acct-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-2"));
    }

    @Test
    void testBalanceComputation() throws Exception {
        Event credit = new Event("evt-bal-1", "acct-bal", "CREDIT", 200, "USD", Instant.now());
        repo.save(credit);

        Event debit = new Event("evt-bal-2", "acct-bal", "DEBIT", 50, "USD", Instant.now());
        repo.save(debit);

        // Balance should be 150
        mockMvc.perform(get("http://localhost:8081/accounts/acct-bal/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("150.0"));
    }

    @Test
    void testValidationRejectsInvalidEvent() throws Exception {
        String invalidEvent = """
        {
          "eventId": "evt-invalid",
          "accountId": "acct-x",
          "type": "CREDIT",
          "amount": -10,
          "currency": "USD",
          "eventTimestamp": "2026-05-15T14:02:11Z"
        }
        """;

        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content(invalidEvent))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testCircuitBreakerWhenAccountServiceFails() throws Exception {
        Event e = new Event("evt-resiliency", "acct-resiliency", "CREDIT", 100, "USD", Instant.now());

        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content(new ObjectMapper().writeValueAsString(e)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string("Account Service unavailable"));
    }

    @Test
    void testTracePropagation() throws Exception {
        Event e = new Event("evt-trace", "acct-trace", "CREDIT", 75, "USD", Instant.now());

        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content(new ObjectMapper().writeValueAsString(e)))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Trace-Id"));
    }

    @Test
    void testFullIntegrationFlow() throws Exception {
        String eventJson = """
        {
          "eventId": "evt-int-1",
          "accountId": "acct-int",
          "type": "CREDIT",
          "amount": 120,
          "currency": "USD",
          "eventTimestamp": "2026-05-15T14:02:11Z"
        }
        """;

        // Submit event
        mockMvc.perform(post("/events")
                        .contentType("application/json")
                        .content(eventJson))
                .andExpect(status().isOk());

        // Verify event listing
        mockMvc.perform(get("/events?account=acct-int"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-int-1"));

        // Verify balance from Account Service
        mockMvc.perform(get("http://localhost:8081/accounts/acct-int/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("120.0"));
    }

}
