package com.praansu.ledgercore.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LedgerTest {

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void transferMovesBalanceFromSourceToDestination() {
        UUID from = UUID.randomUUID();
        UUID to = UUID.randomUUID();
        Ledger ledger = new Ledger();

        ledger.apply(Journal.transfer(from, to, bd("100.00")));

        assertMoney("100.00", ledger.balanceOf(to));
        assertMoney("-100.00", ledger.balanceOf(from));
        assertTrue(ledger.trialBalanceHolds());
    }

    @Test
    void trialBalanceHoldsAfterSeveralJournals() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        Ledger ledger = new Ledger();

        ledger.apply(Journal.transfer(a, b, bd("250.50")));
        ledger.apply(Journal.transfer(b, c, bd("75.25")));
        ledger.apply(Journal.transfer(c, a, bd("10.00")));

        assertMoney("-240.50", ledger.balanceOf(a));
        assertMoney("175.25", ledger.balanceOf(b));
        assertMoney("65.25", ledger.balanceOf(c));
        assertTrue(ledger.trialBalanceHolds());
    }

    @Test
    void unbalancedJournalIsRejectedAtConstruction() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Journal(List.of(Posting.debit(a, bd("10.00")), Posting.credit(b, bd("9.00")))));

        assertTrue(e.getMessage().contains("not balanced"));
    }

    @Test
    void postingMustHaveExactlyOneSide() {
        UUID a = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> new Posting(a, bd("5.00"), bd("5.00")));
        assertThrows(IllegalArgumentException.class,
                () -> new Posting(a, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void postingRejectsNegativeAndSubCentAmounts() {
        UUID a = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> Posting.debit(a, bd("-1.00")));
        assertThrows(IllegalArgumentException.class, () -> Posting.debit(a, bd("10.005")));
    }

    @Test
    void transferToSameAccountIsRejected() {
        UUID a = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> Journal.transfer(a, a, bd("1.00")));
    }

    @Test
    void amountsAreNormalizedToTwoFractionDigits() {
        Posting p = Posting.debit(UUID.randomUUID(), new BigDecimal("5"));
        assertEquals("5.00", p.debit().toPlainString());
        assertEquals("0.00", p.credit().toPlainString());
    }

    @Test
    void unknownAccountHasZeroBalance() {
        Ledger ledger = new Ledger();
        assertMoney("0.00", ledger.balanceOf(UUID.randomUUID()));
        assertFalse(ledger.balanceOf(UUID.randomUUID()).equals(BigDecimal.ONE));
    }
}
