-- event_id уникален: одно событие Kafka не создаст два уведомления.
create table notifications (
    id         bigint generated always as identity primary key,
    event_id   uuid         not null unique,
    recipient  varchar(255) not null,
    text       varchar(500) not null,
    created_at timestamp with time zone not null default now()
);

create index idx_notifications_recipient on notifications(recipient);
