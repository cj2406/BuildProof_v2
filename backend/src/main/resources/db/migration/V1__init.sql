-- Column types are chosen to match the JPA entities exactly (ddl-auto=validate).

create table app_user (
    id          uuid primary key,
    google_sub  varchar(100)  not null unique,
    email       varchar(320)  not null,
    name        varchar(200)  not null,
    picture_url varchar(1000),
    role        varchar(20)   not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null
);

create table track (
    id          uuid primary key,
    name        varchar(100)  not null,
    description varchar(1000) not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null
);

create table task (
    id           uuid primary key,
    track_id     uuid          not null references track (id) on delete cascade,
    title        varchar(150)  not null,
    instructions varchar(20000) not null,
    position     integer       not null,
    created_at   timestamptz   not null,
    updated_at   timestamptz   not null
);
create index idx_task_track on task (track_id, position);

create table starter_code (
    id         uuid primary key,
    task_id    uuid           not null references task (id) on delete cascade,
    language   varchar(20)    not null,
    code       varchar(20000) not null,
    created_at timestamptz    not null,
    updated_at timestamptz    not null,
    unique (task_id, language)
);

create table test_case (
    id              uuid primary key,
    task_id         uuid         not null references task (id) on delete cascade,
    position        integer      not null,
    input           varchar(5000) not null,
    expected_output varchar(5000) not null,
    hidden          boolean      not null,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);
create index idx_test_case_task on test_case (task_id, position);

create table submission (
    id           uuid primary key,
    user_id      uuid          not null references app_user (id) on delete cascade,
    task_id      uuid          not null references task (id) on delete cascade,
    language     varchar(20)   not null,
    source_code  varchar(20000) not null,
    status       varchar(30)   not null,
    message      varchar(5000),
    passed_count integer       not null,
    total_count  integer       not null,
    time_ms      integer,
    memory_kb    integer,
    created_at   timestamptz   not null,
    updated_at   timestamptz   not null
);
create index idx_submission_user_created on submission (user_id, created_at desc);
create index idx_submission_task on submission (task_id);
create index idx_submission_status on submission (status, created_at);

create table submission_result (
    id              uuid primary key,
    submission_id   uuid         not null references submission (id) on delete cascade,
    position        integer      not null,
    hidden          boolean      not null,
    status          varchar(30)  not null,
    passed          boolean      not null,
    input           varchar(5000),
    expected_output varchar(5000),
    actual_output   varchar(5000),
    stderr          varchar(5000),
    time_ms         integer,
    memory_kb       integer,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);
create index idx_submission_result_submission on submission_result (submission_id, position);
