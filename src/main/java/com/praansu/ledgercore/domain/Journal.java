package com.praansu.ledgercore.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A balanced set of postings. The fundamental ledger invariant: total
 * debits must equal total credits, always. Unbalanced journals cannot
 * be constructed.
 */
public record Journal(List<Posting> postings) {

    public Journal {
        Objects.requireNonNull(postings, "postings are required");
        postings = List.copyOf(postings);
        if (postings.size() < 2) {
            throw new IllegalArgumentException("a journal needs at least 2 postings");
        }
        BigDecimal debits = totalDebits(postings);
        BigDecimal credits = totalCredits(postings);
        if (debits.compareTo(credits) != 0) {
            throw new IllegalArgumentException(
                    "journal is not balanced: debits " + debits + " != credits " + credits);
        }
    }

    /** Debit {@code toAccount} and credit {@code fromAccount} by the same amount. */
    public static Journal transfer(UUID fromAccount, UUID toAccount, BigDecimal amount) {
        Objects.requireNonNull(fromAccount, "fromAccount is required");
        Objects.requireNonNull(toAccount, "toAccount is required");
        if (fromAccount.equals(toAccount)) {
            throw new IllegalArgumentException("cannot transfer to the same account");
        }
        return new Journal(List.of(
                Posting.debit(toAccount, amount),
                Posting.credit(fromAccount, amount)));
    }

    public BigDecimal totalDebits() {
        return totalDebits(postings);
    }

    public BigDecimal totalCredits() {
        return totalCredits(postings);
    }

    private static BigDecimal totalDebits(List<Posting> postings) {
        return postings.stream().map(Posting::debit).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal totalCredits(List<Posting> postings) {
        return postings.stream().map(Posting::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
