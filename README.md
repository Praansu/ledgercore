# LedgerCore

A double-entry payment ledger and reconciliation engine in Java 21 / Spring Boot, built for payment products that move real money through gateways like Khalti and eSewa. Started from the test-mode payment work in my ParkX project, where "never mark paid without server-side verification" turned out to be the easy part. LedgerCore is the harder part done properly: balanced journals, idempotent transfers, and a reconciliation trail you can audit.

**Status: foundation slice (L0).** The immutable domain rules and the Postgres schema exist and are tested. The transfer API, security, and gateway webhooks are the next milestones (see Roadmap). Nothing here moves real money yet, and nothing should until the security milestone lands.

## The rules that matter

- **Every journal balances.** Total debits equal total credits, enforced in the domain type itself (`Journal`) and again by a database check constraint on `postings`.
- **One side per posting.** A posting is a debit XOR a credit, at most two fraction digits, never negative. Sub-cent amounts are rejected, not rounded.
- **Money is exact.** `numeric(19,2)` in Postgres, `BigDecimal` in Java. No floating point anywhere near a balance.
- **Retries are safe.** Every journal carries a caller-supplied idempotency key with a unique constraint. Replaying a request lands on the original journal instead of double-posting.

```mermaid
flowchart LR
    subgraph domain["domain (pure Java, no Spring)"]
        P[Posting] --> J[Journal<br/>must balance]
        J --> L[Ledger<br/>balances projection]
    end
    subgraph db[Postgres via Flyway + JPA]
        A[ledger_accounts] --- PO[postings]
        JO[journals] --- PO
    end
    J -.mapped to.-> JO
    PO -.mapped to.-> P
```

## Quick start

With Docker (app + Postgres):

```bash
docker compose up --build
curl http://localhost:8080/
curl http://localhost:8080/actuator/health
```

Without Docker, you need a Postgres reachable at `SPRING_DATASOURCE_URL` (see `.env.example`), then:

```bash
./mvnw test        # unit tests, no database needed
docker compose up -d db   # Postgres for the integration tests
./mvnw verify      # also runs persistence tests against that Postgres
./mvnw spring-boot:run
```

## Layout

```
src/main/java/com/praansu/ledgercore/
  domain/        pure rules: Posting, Journal, Ledger, AccountType
  persistence/   JPA entities + Spring Data repositories
  web/           HTTP surface (info endpoint for now)
src/main/resources/
  application.yml
  db/migration/  Flyway schema versions (V1: accounts, journals, postings)
src/test/java/com/praansu/ledgercore/
  domain/        LedgerTest: the invariants, as executable rules
  persistence/   LedgerPersistenceIT: real Postgres (CI service / compose db)
```

## Roadmap

- **L0 Foundation (this slice):** domain rules, schema, Docker stack, CI.
- **L1 Accounts + transfers:** account management and a transfer API with idempotency keys, OpenAPI docs.
- **L2 Security + webhooks:** JWT access/refresh rotation, role checks, Khalti/eSewa test-mode webhooks with signature verification, transactional outbox.
- **L3 Reconciliation:** scheduled ledger-vs-gateway comparison, break classification (rules first), admin console with a journal graph and chaos buttons (duplicate/delay/replay a webhook and watch the invariants hold).
- **AI layer (after L3):** reconciliation copilot and anomaly scoring, advisory-only with human approval, each feature shipped with a golden-dataset eval harness. AI never posts money; ledger rules decide.

## What I learned building the foundation

- Enforcing balance in the type (`Journal` cannot exist unbalanced) beats remembering to check it in services.
- Postgres lets the database carry the same invariant a second time (the debit-XOR-credit check). Belt and braces is correct when the thing being protected is money.
- Money scale is a domain decision, not a formatting detail: rejecting `10.005` loudly is better than rounding it quietly.

MIT licensed. See `LICENSE`.
