-- Course ids come from the curriculum YAML, so they are plain text, not foreign keys.

create table completion (
    course_id    text        not null,
    item_type    text        not null check (item_type in ('LESSON', 'PROJECT')),
    item_index   integer     not null check (item_index >= 0),
    completed_at timestamptz not null default now(),
    primary key (course_id, item_type, item_index)
);

-- One row per flashcard. The scheduling columns mirror an FSRS card:
-- state 1 = learning, 2 = review, 3 = relearning.
create table flashcard (
    id          bigint generated always as identity primary key,
    course_id   text,
    front       text             not null,
    back        text             not null,
    state       smallint         not null default 1 check (state between 1 and 3),
    step        integer,
    stability   double precision,
    difficulty  double precision,
    due         timestamptz      not null,
    last_review timestamptz,
    created_at  timestamptz      not null default now(),
    updated_at  timestamptz      not null default now()
);

create index flashcard_due_idx on flashcard (due);
create index flashcard_course_idx on flashcard (course_id);

-- Every rating given, kept so the FSRS parameters can be tuned later.
create table review_log (
    id          bigint generated always as identity primary key,
    card_id     bigint           not null references flashcard (id) on delete cascade,
    rating      smallint         not null check (rating between 1 and 4),
    reviewed_at timestamptz      not null,
    state       smallint         not null,
    stability   double precision not null,
    difficulty  double precision not null,
    due         timestamptz      not null
);

create index review_log_card_idx on review_log (card_id);

create table practice_entry (
    id           bigint generated always as identity primary key,
    course_id    text,
    title        text        not null,
    answer_md    text        not null,
    feedback_md  text        not null default '',
    minutes      integer     not null default 0 check (minutes >= 0),
    practiced_on date        not null,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now()
);

create index practice_entry_day_idx on practice_entry (practiced_on desc);
create index practice_entry_course_idx on practice_entry (course_id);
