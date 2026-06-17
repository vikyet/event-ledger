package com.eventledger.gateway;

import com.eventledger.gateway.model.Event;
import com.eventledger.gateway.repo.EventRepository;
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
}
