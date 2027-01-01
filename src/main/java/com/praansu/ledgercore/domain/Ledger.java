package com.praansu.ledgercore.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * In-memory projection of account balances from applied journals.
 * Balances are debit-minus-credit: a credit-normal account (for
 * example a customer wallet liability) therefore shows a negative raw
 * balance equal to what it owes its owner. The trial balance (sum of
 * all balances) is always zero when only balanced journals are applied.
 */
public final class Ledger {

    private final Map<UUID, BigDecimal> debitMinusCredit = new HashMap<>();

    public void apply(Journal journal) {
        for (Posting posting : journal.postings()) {
            debitMinusCredit.merge(
                    posting.accountId(),
                    posting.debit().subtract(posting.credit()),
                    BigDecimal::add);
        }
    }

    public BigDecimal balanceOf(UUID accountId) {
        return debitMinusCredit.getOrDefault(accountId, BigDecimal.ZERO.setScale(2));
    }

    public Map<UUID, BigDecimal> balances() {
        return Collections.unmodifiableMap(new HashMap<>(debitMinusCredit));
    }

    public boolean trialBalanceHolds() {
        BigDecimal sum = debitMinusCredit.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.compareTo(BigDecimal.ZERO) == 0;
    }
}
