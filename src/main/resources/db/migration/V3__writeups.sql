-- One write-up per finished project. It can be tied to a course, or stand on its own.
create table writeup (
    id           bigint generated always as identity primary key,
    project_name text        not null,
    course_id    text,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now()
);

-- The answers, one row per question. The questions themselves live in the code,
-- so adding a question later needs no new table.
create table writeup_answer (
    writeup_id bigint not null references writeup (id) on delete cascade,
    form       text   not null check (form in ('README', 'REVIEW', 'PORTFOLIO')),
    question   text   not null,
    answer     text   not null,
    primary key (writeup_id, form, question)
);
