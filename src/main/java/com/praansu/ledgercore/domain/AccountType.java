package com.praansu.ledgercore.domain;

/**
 * Classic accounting account categories. ASSET and EXPENSE accounts are
 * normally debit-balance; LIABILITY, EQUITY and REVENUE accounts are
 * normally credit-balance. Balances in {@link Ledger} are tracked as
 * debit-minus-credit regardless of type.
 */
public enum AccountType {
    ASSET,
    LIABILITY,
    EQUITY,
    REVENUE,
    EXPENSE
}
