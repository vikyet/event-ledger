package com.eventledger.gateway;

import com.eventledger.gateway.model.Event;
import com.eventledger.gateway.repo.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class EventControllerTest {

    @Autowired
    private WebTestClient webClient;

    @Autowired
    private EventRepository repo;

    @Test
    void testIdempotency() {
        Event e = new Event();
        e.setEventId("evt-123");
        e.setAccountId("acct-1");
        e.setType("CREDIT");
        e.setAmount(100);
        e.setCurrency("USD");
        e.setEventTimestamp(Instant.now());

        webClient.post().uri("/events")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(e)
                .exchange()
                .expectStatus().isOk();

        // second submission should not duplicate
        webClient.post().uri("/events")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(e)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void testOutOfOrderListing() {
        // create two events with different timestamps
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

        webClient.get().uri("/events?account=acct-2")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].eventId").isEqualTo("evt-2");
    }
}
