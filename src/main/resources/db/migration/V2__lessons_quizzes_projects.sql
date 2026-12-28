-- A flashcard made from a quiz question remembers which question it came from,
-- so taking the quiz again doesn't add the same card twice. Hand-made cards leave it empty.
alter table flashcard add column source_key text;
create unique index flashcard_source_key_idx on flashcard (source_key);

-- One row per quiz taken.
create table quiz_attempt (
    id            bigint generated always as identity primary key,
    course_id     text        not null,
    lesson_index  integer     not null check (lesson_index >= 1),
    correct_count integer     not null check (correct_count >= 0),
    question_count integer    not null check (question_count >= 1),
    passed        boolean     not null,
    taken_at      timestamptz not null default now()
);

create index quiz_attempt_lesson_idx on quiz_attempt (course_id, lesson_index);

-- The conversation with the project guide, one row per message, per course project.
create table guide_message (
    id         bigint generated always as identity primary key,
    course_id  text        not null,
    role       text        not null check (role in ('USER', 'ASSISTANT')),
    body       text        not null,
    created_at timestamptz not null default now()
);

create index guide_message_course_idx on guide_message (course_id, id);
create index guide_message_day_idx on guide_message (created_at);

-- Small settings chosen in the app, such as which IDE you use.
create table app_setting (
    name       text primary key,
    value      text        not null,
    updated_at timestamptz not null default now()
);
