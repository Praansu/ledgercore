package com.praansu.ledgercore.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "journals")
public class JournalEntity {

    @Id
    @GeneratedValue
    private UUID id;

    /** Optional external reference, e.g. the gateway transaction id. */
    private String reference;

    /**
     * Caller-supplied deduplication key. A payment retried with the
     * same key must land on this row, never create a second journal.
     */
    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(length = 512)
    private String description;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<PostingEntity> postings = new ArrayList<>();

    protected JournalEntity() {
    }

    public JournalEntity(String idempotencyKey, String reference, String description) {
        this.idempotencyKey = idempotencyKey;
        this.reference = reference;
        this.description = description;
    }

    public void addPosting(PostingEntity posting) {
        postings.add(posting);
        posting.setJournal(this);
    }

    public UUID getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<PostingEntity> getPostings() {
        return postings;
    }
}
