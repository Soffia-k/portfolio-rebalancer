-- Владелец инвестора (а через него и портфелей). NULL у строк из V2: их видит только ADMIN.
alter table investors add column owner_id bigint references app_users(id);

create index idx_investors_owner on investors(owner_id);
