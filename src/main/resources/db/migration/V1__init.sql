create table merchants (
    id uuid primary key,
    name varchar(120) not null,
    api_key varchar(128) not null unique,
    webhook_url varchar(400) not null,
    webhook_secret varchar(128) not null,
    active boolean not null,
    created_at timestamptz not null
);

create table payments (
    id uuid primary key,
    merchant_id uuid not null,
    merchant_payment_id varchar(100) not null,
    amount_minor bigint not null,
    currency varchar(3) not null,
    description varchar(300),
    customer_email varchar(200),
    customer_ip varchar(50),
    status varchar(20) not null,
    risk_decision varchar(20) not null,
    risk_reason varchar(200),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    confirmed_at timestamptz,
    refunded_at timestamptz,
    refunded_amount_minor bigint,
    version bigint not null default 0,
    constraint uk_payment_merchant_external unique (merchant_id, merchant_payment_id),
    constraint fk_payment_merchant foreign key (merchant_id) references merchants (id)
);

create index idx_payments_merchant_created_at on payments (merchant_id, created_at desc);

create table idempotency_records (
    id uuid primary key,
    merchant_id uuid not null,
    operation varchar(40) not null,
    idempotency_key varchar(120) not null,
    request_hash varchar(64) not null,
    status varchar(30) not null,
    resource_id varchar(64),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint uk_idempotency_scope unique (merchant_id, operation, idempotency_key),
    constraint fk_idempotency_merchant foreign key (merchant_id) references merchants (id)
);

create index idx_idempotency_lookup on idempotency_records (merchant_id, operation, idempotency_key);

create table webhook_events (
    id uuid primary key,
    merchant_id uuid not null,
    payment_id uuid not null,
    event_type varchar(60) not null,
    payload text not null,
    status varchar(20) not null,
    attempts integer not null,
    next_attempt_at timestamptz not null,
    last_error varchar(400),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint fk_webhook_merchant foreign key (merchant_id) references merchants (id),
    constraint fk_webhook_payment foreign key (payment_id) references payments (id)
);

create index idx_webhook_due on webhook_events (status, next_attempt_at);

create table processed_webhooks (
    id uuid primary key,
    event_id varchar(80) not null,
    processed_at timestamptz not null,
    constraint uk_processed_webhook_event unique (event_id)
);
