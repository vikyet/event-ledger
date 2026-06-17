package com.eventledger.gateway.controller;

import com.eventledger.gateway.model.Event;
import com.eventledger.gateway.repo.EventRepository;
import com.eventledger.gateway.service.AccountClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/events")
public class EventController {
    private final EventRepository repo;
    private final AccountClient accountClient;

    public EventController(EventRepository repo, AccountClient accountClient) {
        this.repo = repo;
        this.accountClient = accountClient;
    }

    @PostMapping
    public ResponseEntity<?> createEvent(@RequestBody Event event) {
        Optional<Event> existing = repo.findById(event.getEventId());
        if (existing.isPresent()) {
            return ResponseEntity.ok(existing.get());
        }
        repo.save(event);
        String result = accountClient.applyTransaction(event);
        if ("Account Service unavailable".equals(result)) {
            return ResponseEntity.status(503).body("Account Service unavailable");
        }
        return ResponseEntity.ok(event);
    }


    @GetMapping("/{id}")
    public ResponseEntity<?> getEvent(@PathVariable String id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<?> listEvents(@RequestParam(name="account") String account) {
        return ResponseEntity.ok(repo.findByAccountIdOrderByEventTimestampAsc(account));
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok("{\"status\":\"UP\"}");
    }
}
