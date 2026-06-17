package com.eventledger.account.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Account {
    @Id
    private String accountId;
    private double balance;

    // getters and setters
}
