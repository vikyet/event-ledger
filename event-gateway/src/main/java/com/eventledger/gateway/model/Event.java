package com.eventledger.gateway.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class Event {
    @Id
    private String eventId;
    private String accountId;
    private String type;
    private double amount;
    private String currency;
    private Instant eventTimestamp;

    // getters and setters
}
