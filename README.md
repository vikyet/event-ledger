# Event Ledger System

## Overview
Two microservices:
- Event Gateway API: receives events, validates, enforces idempotency, stores locally.
- Account Service: manages balances and transactions.

## Setup
- Prerequisites: Java 17, Maven, Docker
- Build: `mvn clean install`
- Run: `docker-compose up`

## Tests
Run: `mvn test`

## Resiliency
We use a **circuit breaker** in the Gateway → Account Service call. If the Account Service fails repeatedly, the breaker opens and Gateway returns `503 Service Unavailable`. This prevents cascading failures and protects resources.
