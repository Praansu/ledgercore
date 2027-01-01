-- LedgerCore initial schema.
-- Money is numeric(19,2) end to end. A posting carries a debit XOR a
-- credit; the check constraint mirrors the domain rule so bad rows
-- cannot land even if application code regresses.

create table ledger_accounts (
    id         uuid primary key default gen_random_uuid(),
    code       varchar(64) not null unique,
    name       varchar(255) not null,
    type       varchar(32) not null check (type in ('ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE')),
    currency   varchar(3) not null default 'NPR',
    active     boolean not null default true,
    created_at timestamptz not null default now()
);

create table journals (
    id              uuid primary key default gen_random_uuid(),
    reference       varchar(255),
    idempotency_key varchar(255) not null unique,
    description     varchar(512),
    created_at      timestamptz not null default now()
);

create table postings (
    id         uuid primary key default gen_random_uuid(),
    journal_id uuid not null references journals (id) on delete cascade,
    account_id uuid not null references ledger_accounts (id),
    debit      numeric(19, 2) not null default 0 check (debit >= 0),
    credit     numeric(19, 2) not null default 0 check (credit >= 0),
    check ((debit > 0) <> (credit > 0))
);

create index idx_postings_journal_id on postings (journal_id);
create index idx_postings_account_id on postings (account_id);
create index idx_journals_created_at on journals (created_at desc);
