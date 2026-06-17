package com.eventledger.account.controller;

import com.eventledger.account.model.Account;
import com.eventledger.account.repo.AccountRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController {
    private final AccountRepository repo;

    public AccountController(AccountRepository repo) {
        this.repo = repo;
    }

    @PostMapping("/{accountId}/transactions")
    public ResponseEntity<?> applyTransaction(@PathVariable String accountId,
                                              @RequestBody TransactionRequest req) {
        Account acc = repo.findById(accountId).orElse(new Account());
        acc.setAccountId(accountId);
        double balance = acc.getBalance();
        if ("CREDIT".equals(req.type)) balance += req.amount;
        else if ("DEBIT".equals(req.type)) balance -= req.amount;
        acc.setBalance(balance);
        repo.save(acc);
        return ResponseEntity.ok(acc);
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<?> getBalance(@PathVariable String accountId) {
        return repo.findById(accountId)
                .map(a -> ResponseEntity.ok(a.getBalance()))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok("{\"status\":\"UP\"}");
    }
}

class TransactionRequest {
    public String type;
    public double amount;
}
