## Code style

- Declare private fields together at the top of the class.
- Make a value a field only if the object must remember it after the method ends.
- Use the smallest scope that lasts as long as the value is needed. Loop counters
  go in the loop; running totals go just outside it.
- Initialize with a real value at declaration or in the constructor. Avoid null
  placeholders; if null is unavoidable, comment why.
- Put blank lines between logical blocks and between methods. Do not cramp
  indentation or spacing.
- One statement per line. No dense one-liners or nested ternaries.
- Use descriptive variable and method names that say what a value holds or what a
  method does.
- Run the project's formatter and linter, if configured, before calling a task done.
