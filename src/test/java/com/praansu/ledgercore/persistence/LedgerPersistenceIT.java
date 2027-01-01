package com.praansu.ledgercore.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.praansu.ledgercore.domain.AccountType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs against a real Postgres via Testcontainers (`mvn verify`, or CI
 * where Docker is available). Surefire skips *IT classes, so
 * `mvn test` stays fast and Docker-free locally.
 */
@SpringBootTest
@Testcontainers
class LedgerPersistenceIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private LedgerAccountRepository accounts;

    @Autowired
    private JournalRepository journals;

    @Test
    @Transactional
    void journalAndPostingsRoundTripBalanced() {
        LedgerAccountEntity wallet = accounts.save(
                new LedgerAccountEntity("WALLET-1", "Wallet 1", AccountType.LIABILITY));
        LedgerAccountEntity clearing = accounts.save(
                new LedgerAccountEntity("CLEARING-1", "Gateway Clearing", AccountType.ASSET));

        JournalEntity journal = new JournalEntity("idem-roundtrip-1", "TXN-1", "test top-up");
        journal.addPosting(new PostingEntity(clearing, new BigDecimal("250.00"), BigDecimal.ZERO.setScale(2)));
        journal.addPosting(new PostingEntity(wallet, BigDecimal.ZERO.setScale(2), new BigDecimal("250.00")));
        JournalEntity saved = journals.saveAndFlush(journal);

        JournalEntity loaded = journals.findById(saved.getId()).orElseThrow();
        assertEquals(2, loaded.getPostings().size());
        BigDecimal debits = loaded.getPostings().stream().map(PostingEntity::getDebit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = loaded.getPostings().stream().map(PostingEntity::getCredit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, debits.compareTo(new BigDecimal("250.00")));
        assertEquals(0, debits.compareTo(credits));
        assertTrue(accounts.findByCode("WALLET-1").isPresent());
        assertTrue(journals.findByIdempotencyKey("idem-roundtrip-1").isPresent());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedByTheDatabase() {
        journals.saveAndFlush(new JournalEntity("idem-dup-1", null, "first"));
        assertThrows(DataIntegrityViolationException.class,
                () -> journals.saveAndFlush(new JournalEntity("idem-dup-1", null, "retry")));
    }
}
