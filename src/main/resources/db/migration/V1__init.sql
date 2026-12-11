create table investors (
    id        bigint generated always as identity primary key,
    full_name varchar(100) not null
);

create table portfolios (
    id              bigint generated always as identity primary key,
    investor_id     bigint       not null references investors(id),
    name            varchar(100) not null,
    tolerance_band  double precision not null check (tolerance_band > 0)
);

create index idx_portfolios_investor on portfolios(investor_id);

create table instruments (
    id     bigint generated always as identity primary key,
    ticker varchar(10)  not null unique,
    name   varchar(100) not null,
    type   varchar(20)  not null check (type in ('STOCK', 'BOND'))
);

create index idx_instruments_type on instruments(type);