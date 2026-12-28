# ClaudeCollage: notes for Claude Code

A private, self-hosted study app: Spring Boot 4, Java 21, PostgreSQL, Thymeleaf and htmx.
See README.md for how to run it.

## Code style
- Declare private fields together at the top of the class.
- Make a value a field only if the object must remember it
  after the method ends.
- Use the smallest scope that lasts as long as the value is
  needed. Loop counters go in the loop; running totals go
  just outside it.
- Initialize with a real value at declaration or in the
  constructor. Avoid null placeholders; if unavoidable,
  comment why.
- Put blank lines between logical blocks and between methods.
- One statement per line. No dense one-liners or nested ternaries.
- Use descriptive variable and method names.
- Run the formatter and linter before calling a task done.

## Architecture
- Folders by feature (`curriculum`, `content`, `reading`, `project`, `progress`, `review`, `practice`,
  `today`, `security`), with strict layers inside each feature: controller -> service -> repository.
- A controller calls only services, never a repository.
- One feature uses another only through its service (or `Curriculum` and `ContentLibrary`, the
  read-only APIs of the curriculum and content features). A repository is used only inside its
  own package.
- Lessons, quizzes and project briefs are files under `src/main/resources/curriculum/`; their
  format is in `docs/content-format.md`.
- `review/fsrs` stays plain Java with no Spring, so it's easy to test.
- Shared web pieces live in `web/`; shared helpers in `support/`.
- `ArchitectureTest` checks these rules in `mvn verify`.

## Formatter, linter and tests
- Format: `mvn spotless:apply` (Palantir Java Format, 4-space indents, 120 columns).
- Check everything: `mvn verify`. It fails if code isn't formatted (Spotless), breaks a rule in
  `config/checkstyle.xml` (Checkstyle), or a test fails. Integration tests (`*IT`) need Docker running.
- Lint only: `mvn checkstyle:check`.
- The linter can't check every rule above (null placeholders, nested ternaries, scope).
  Check those by reading the diff.
