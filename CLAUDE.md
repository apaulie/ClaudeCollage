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

## Formatter, linter and tests
- Format: `mvn spotless:apply` (Palantir Java Format, 4-space indents, 120 columns).
- Check everything: `mvn verify`. It fails if code isn't formatted (Spotless), breaks a rule in
  `config/checkstyle.xml` (Checkstyle), or a test fails. Integration tests (`*IT`) need Docker running.
- Lint only: `mvn checkstyle:check`.
- The linter can't check every rule above (null placeholders, nested ternaries, scope).
  Check those by reading the diff.
