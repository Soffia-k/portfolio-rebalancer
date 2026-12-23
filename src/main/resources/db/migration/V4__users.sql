create table app_users (
    id            bigint generated always as identity primary key,
    email         varchar(255) not null unique,
    password_hash varchar(100) not null,
    role          varchar(20)  not null check (role in ('USER', 'ADMIN'))
);
