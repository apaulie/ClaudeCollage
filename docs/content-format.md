# Writing lessons, quizzes and projects

Everything you read inside the app lives in `src/main/resources/curriculum/content/`,
one folder per course id from `curriculum.yaml`:

```
curriculum/content/
  tools/
    lesson-01.md      the reading for lesson 1
    lesson-01.yaml    its quiz and the sources it draws on
    lesson-02.md
    lesson-02.yaml
    project.yaml      the course project: brief, milestones, folder setup
curriculum/scaffolds/
  java-maven-library.yaml   folder layouts and setup steps, shared by projects
```

The app reads these files at startup and stops with a list of problems if one is wrong,
the same way it checks `curriculum.yaml`. A lesson without files shows the course
materials instead, with a note that the reading isn't written yet.

## The reading (`lesson-NN.md`)

Plain Markdown. `NN` is the lesson number from `curriculum.yaml`, two digits.

- Start headings at `##`. The page already shows the lesson title as the main heading.
- Math: `$x^2$` inline, `$$\sum_{i=1}^n i$$` on its own line (KaTeX).
- Code: fenced blocks with a language, such as ` ```java ` or ` ```bash `.
- Tables: GitHub-style pipe tables.
- No raw HTML (it is shown as text) and no images yet.

How a reading is written:

- **Original words.** Readings are written for this app. The courses in the plan are
  named as sources, never copied. A short quote is fine when the exact wording matters
  (a definition), with the source named.
- **Plain language first, then the proper term.** Explain the idea in everyday words,
  then give its name in bold: "a program that reads your commands and runs them is a
  **shell**".
- **An analogy for each big idea**, and a worked example for each technique.
- **Small sections.** One idea per `##` section, a few short paragraphs each.
- **Try it** blocks: a short exercise he can do in a terminal or on paper, as a
  `> **Try it:** ...` quote.
- **End with "## Key terms"** (a short list, term then one-line meaning) and
  "## Going further", which names the matching part of the plan's course material
  (lecture, chapter or section) for anyone who wants a second explanation.
- Code follows the code style in `CLAUDE.md`: descriptive names, one statement per
  line, blank lines between blocks.
- Aim for 1,500 to 2,500 words: about an hour with the Try it blocks.

## The quiz and sources (`lesson-NN.yaml`)

```yaml
summary: One sentence on what this lesson teaches.
minutes: 60                 # rough time for the reading and its Try it blocks
sources:                    # what this reading draws on, by name
  - name: 'MIT, "The Missing Semester of Your CS Education", lecture 1: Course overview + the shell'
    note: The lecture video covers the same ground with live examples.
quiz:
  passPercent: 80           # optional, 80 if left out
  questions:
    - id: what-is-a-shell   # unique within the lesson; lowercase and dashes
      kind: choice          # choice: pick one
      prompt: What does a shell do?
      choices:
        - Reads commands you type and runs programs for you
        - Draws windows on the screen
        - Stores files on the disk
      answer: [0]           # the index of the right choice, counting from 0
      explain: Why that's right, and what the wrong ones mix it up with.

    - id: absolute-paths
      kind: multi           # multi: tick every right answer
      prompt: Which of these are absolute paths?
      choices: [/home/ap, ../notes, /etc/hosts, notes.txt]
      answer: [0, 2]
      explain: An absolute path starts at the root, /.

    - id: count-lines
      kind: short           # short: type the answer
      prompt: Which command counts the lines in notes.txt?
      accept: ["wc -l notes.txt", "wc -l < notes.txt", "cat notes.txt | wc -l"]
      explain: wc counts; -l asks for lines.
```

Rules the app checks:

- Every question has an `id`, a `kind`, a `prompt` and an `explain`.
- `choice` has 2 to 6 `choices` and exactly one `answer`; `multi` has 2 to 6 `choices`
  and one or more `answer`s; `short` has one or more `accept` strings.
- Short answers are compared without regard to case, and with runs of spaces treated
  as one, so keep `accept` lists to the real variations.
- A quiz has 5 to 12 questions. Mix the kinds: mostly `choice`, a few `multi` and,
  where a command or a number is the answer, `short`.
- Prompts and explanations can use Markdown and math.

Good questions check understanding, not memory of the reading's wording: ask what a
command prints, which step comes next, what goes wrong if..., which of these is true.
Wrong choices should be mistakes a learner really makes.

After a quiz, every missed question becomes a flashcard in Review (once; retaking the
quiz doesn't add it twice), and passing marks the lesson done.

## The project (`project.yaml`)

```yaml
title: Proof notebook
summary: What you build and why, in two or three sentences.
language: markdown          # shown on the page and given to Claude
scaffold: markdown-notebook # a file in curriculum/scaffolds/, without .yaml
folder: proof-notebook      # the project folder's name, under ~/projects
goals:                      # what the finished project shows
  - ...
milestones:                 # the order to build it in; Claude works through these
  - title: Set up the notebook
    detail: ...
outOfScope:                 # what Claude should steer away from
  - ...
```

## Scaffolds (`curriculum/scaffolds/NAME.yaml`)

A scaffold is a folder layout and the steps to make it, for one kind of project.
`{{folder}}` in any text is replaced with the project's folder name, `{{package}}`
with a Java package made from it (`io.github.apaulie.dsalibrary`) and `{{packagePath}}`
with that package as folders (`io/github/apaulie/dsalibrary`). `folders` must be
relative paths of plain names, with no `..`; the launcher script makes them, empty,
inside the project folder.

```yaml
title: Java library with Maven
folders:                     # empty directories the launcher script makes
  - src/main/java/{{packagePath}}
  - src/test/java/{{packagePath}}
tree: |
  {{folder}}/
    pom.xml
    src/main/java/...
steps:
  - title: Make the folder
    explain: Why this step matters.
    commands: |
      mkdir -p ~/projects/{{folder}}
```
