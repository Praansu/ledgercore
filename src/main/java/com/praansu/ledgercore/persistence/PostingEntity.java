package com.praansu.ledgercore.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "postings")
public class PostingEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_id", nullable = false)
    private JournalEntity journal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private LedgerAccountEntity account;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal debit = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal credit = BigDecimal.ZERO.setScale(2);

    protected PostingEntity() {
    }

    public PostingEntity(LedgerAccountEntity account, BigDecimal debit, BigDecimal credit) {
        this.account = account;
        this.debit = debit;
        this.credit = credit;
    }

    public UUID getId() {
        return id;
    }

    public JournalEntity getJournal() {
        return journal;
    }

    void setJournal(JournalEntity journal) {
        this.journal = journal;
    }

    public LedgerAccountEntity getAccount() {
        return account;
    }

    public BigDecimal getDebit() {
        return debit;
    }

    public BigDecimal getCredit() {
        return credit;
    }
}
