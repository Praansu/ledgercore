package com.praansu.ledgercore.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.praansu.ledgercore.domain.AccountType;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs against a real Postgres: the CI service container, or locally
 * the docker-compose db (`docker compose up -d db`, port 5432 published).
 * Surefire skips *IT classes, so `mvn test` stays fast and
 * database-free. Keys and codes carry random suffixes so the tests
 * can rerun against the same persistent database.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/ledgercore}",
        "spring.datasource.username=${TEST_DB_USERNAME:ledgercore}",
        "spring.datasource.password=${TEST_DB_PASSWORD:ledgercore}"
})
class LedgerPersistenceIT {

    @Autowired
    private LedgerAccountRepository accounts;

    @Autowired
    private JournalRepository journals;

    @Test
    @Transactional
    void journalAndPostingsRoundTripBalanced() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        LedgerAccountEntity wallet = accounts.save(
                new LedgerAccountEntity("WALLET-" + suffix, "Wallet " + suffix, AccountType.LIABILITY));
        LedgerAccountEntity clearing = accounts.save(
                new LedgerAccountEntity("CLEAR-" + suffix, "Gateway Clearing", AccountType.ASSET));

        JournalEntity journal = new JournalEntity("idem-roundtrip-" + suffix, "TXN-1", "test top-up");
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
        assertTrue(accounts.findByCode("WALLET-" + suffix).isPresent());
        assertTrue(journals.findByIdempotencyKey("idem-roundtrip-" + suffix).isPresent());
    }

    @Test
    void duplicateIdempotencyKeyIsRejectedByTheDatabase() {
        String key = "idem-dup-" + UUID.randomUUID();
        journals.saveAndFlush(new JournalEntity(key, null, "first"));
        assertThrows(DataIntegrityViolationException.class,
                () -> journals.saveAndFlush(new JournalEntity(key, null, "retry")));
    }
}
