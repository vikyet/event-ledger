package com.eventledger.gateway.service;

import com.eventledger.gateway.model.Event;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class AccountClient {
    private final RestTemplate restTemplate = new RestTemplate();

    @CircuitBreaker(name = "accountService", fallbackMethod = "fallbackApply")
    public String applyTransaction(Event event) {
        String url = "http://account-service:8080/accounts/" + event.getAccountId() + "/transactions";
        return restTemplate.postForObject(url,
                new TransactionRequest(event.getType(), event.getAmount()), String.class);
    }

    public String fallbackApply(Event event, Throwable t) {
        return "Account Service unavailable";
    }

    static class TransactionRequest {
        public String type;
        public double amount;
        public TransactionRequest(String type, double amount) {
            this.type = type;
            this.amount = amount;
        }
    }
}
