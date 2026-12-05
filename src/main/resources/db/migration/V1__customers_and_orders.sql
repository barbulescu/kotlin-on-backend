create table customer (
    id    bigint generated always as identity primary key,
    name  varchar(255) not null,
    email varchar(255)
);

create table orders (
    id          bigint generated always as identity primary key,
    customer_id bigint         not null references customer (id),
    item        varchar(255)   not null,
    amount      numeric(19, 2) not null,
    created_at  timestamp(6) with time zone not null
);
