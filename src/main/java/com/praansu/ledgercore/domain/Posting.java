package com.praansu.ledgercore.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

/**
 * One side of a journal entry: money either debited or credited to an
 * account, never both and never neither. Amounts are exact decimal
 * money with at most two fraction digits; sub-cent precision is
 * rejected instead of being silently rounded.
 */
public record Posting(UUID accountId, BigDecimal debit, BigDecimal credit) {

    public Posting {
        Objects.requireNonNull(accountId, "accountId is required");
        debit = money(debit);
        credit = money(credit);
        boolean hasDebit = debit.signum() > 0;
        boolean hasCredit = credit.signum() > 0;
        if (hasDebit == hasCredit) {
            throw new IllegalArgumentException(
                    "posting must have exactly one of debit/credit greater than zero");
        }
    }

    public static Posting debit(UUID accountId, BigDecimal amount) {
        return new Posting(accountId, amount, BigDecimal.ZERO);
    }

    public static Posting credit(UUID accountId, BigDecimal amount) {
        return new Posting(accountId, BigDecimal.ZERO, amount);
    }

    static BigDecimal money(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        }
        if (value.signum() < 0) {
            throw new IllegalArgumentException("amounts must not be negative: " + value);
        }
        if (value.scale() > 2) {
            throw new IllegalArgumentException(
                    "amounts allow at most 2 fraction digits, got scale " + value.scale());
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
