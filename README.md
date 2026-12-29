# Learning app

A private, self-hosted study app for working through a personal curriculum
built around what junior software, web and DevOps job postings ask for. It
shows the whole plan as a map, tracks lessons and projects, schedules
flashcard reviews with the FSRS algorithm, and keeps a practice log with
Markdown and math.

The curriculum is a short interview-prep module, then 11 modules of hireable
skills (Linux and Git, SQL, Java and Spring Boot, Python, React, web security,
Docker, CI/CD, monitoring, AWS and Kubernetes), plus a C# and .NET elective.
Each module ends in a weekend project built by hand, and the projects grow one
system: CribTrack, a tool crib and calibration tracker for a manufacturing shop.
The project guide teaches without writing code (see [Built by hand](#built-by-hand-the-no-code-guard)).

It runs on a home server (an HP Elite 8300) and is reached only over
Tailscale, a private network built on WireGuard. Nothing is loaded from other
sites: the browser libraries are served by the app itself.

![Today page: the next lesson, reviews due and hours this week](docs/screenshots/today.png)

| Curriculum map | A lesson |
| --- | --- |
| ![Curriculum map with 12 modules in 5 stages, the optional courses and prerequisite arrows](docs/screenshots/map.png) | ![A reading written for the app](docs/screenshots/lesson.png) |

![A project page: the CribTrack API brief, the setup steps and the no-code guard](docs/screenshots/project.png)

The screenshots come from a fresh local run, not real study history.

## What it does

| Page | What you see |
| --- | --- |
| **Today** | Three cards: the next lesson (with a "Mark lesson done" button), reviews due with a 7-day bar strip, and hours logged this week against the 6-hour goal. |
| **Map** | All 12 core modules in 5 stage columns, plus the elective and the optional deep dives, with prerequisite arrows. Courses are colored by status (grey, amber, green) and have different border styles, so status doesn't depend on color alone. Click a course to open it. Hovering lights up its arrows. A plain table of the same courses is below the map. |
| **Course** | Materials, length, what it needs, one checkbox per weekly lesson with a link to its reading, the course project, hours logged and its flashcards. Checking a lesson updates the progress bar in place (htmx). Lessons and projects done from earlier work show a Credit badge with the evidence. |
| **Lesson** | The reading itself, written for this app, with Try it exercises, math and code. Below it: the sources it draws on, then a quiz graded in the app. Passing the quiz marks the lesson done, and every question you miss becomes a flashcard in Review. |
| **Project** | Each course project's own space: the brief and milestones, the folder layout and setup commands for its language, how to open the folder in your IDE, and a Claude guide that stays on that project: a Claude Code launcher script, or a chat in the page (see [Project guide](#project-guide)). |
| **Review** | One card at a time: question, *Show answer*, then *Again / Hard / Good / Easy*, each showing when the card comes back. Keys: Space shows the answer, 1 to 4 rate it. A 14-day strip shows upcoming reviews. |
| **Cards** | Add, edit and delete flashcards. Markdown and math work on both sides. |
| **Practice log** | Your written answer and the feedback on it, side by side, with live preview while you type. Minutes logged feed the Today view. |
| **Write-ups** | Three forms for each finished project: a README write-up, a post-project review and a portfolio blurb. One question per box, each with a short example and a word target. Answers save on their own as you type. The bottom of each page puts your answers together into finished text with a Copy button: Markdown for the README and review, and HTML shaped like the cards on samsonhq.net for the blurb. The wording stays yours: the app only adds capital letters, full stops and a few linking words like "Also,". |

Math is written as `$x^2$` (inline) or `$$\sum_{i=1}^n i$$` (display) and
drawn with KaTeX. Type `\$` for a plain dollar sign.

## Architecture

```mermaid
flowchart LR
    subgraph devices["Your devices"]
        phone["Phone"]
        laptop["ThinkPad"]
        desktop["Desktop"]
    end
    subgraph server["HP Elite 8300 (Docker Compose)"]
        caddy["Caddy<br/>HTTPS, tls internal"]
        app["Spring Boot app<br/>Thymeleaf + htmx"]
        db[("PostgreSQL 16")]
        backup["backup job<br/>nightly pg_dump"]
    end
    drive[("External drive")]
    claude["Claude API<br/>(optional, needs a key)"]

    phone -- "Tailscale" --> caddy
    laptop -- "Tailscale" --> caddy
    desktop -- "Tailscale" --> caddy
    caddy -- "HTTP on the internal network" --> app
    app -- "JDBC" --> db
    backup -- "pg_dump" --> db
    backup --> drive
    app -. "project guide chat, only with ANTHROPIC_API_KEY set" .-> claude
```

- **Running since December 27, 2026** on the HP Elite 8300 (Debian 13), reached
  over Tailscale. It comes back on its own after a reboot.
- **No public port for the app.** Caddy listens only on the server's Tailscale
  address. The app and database have no ports on the host at all.
- **Server-rendered pages.** Thymeleaf renders HTML; htmx swaps small pieces
  (a lesson row, the review card) without a page reload. The only JavaScript
  of our own is a little glue in `app.js` and the map in `map.js`.
- **Curriculum as files.** Stages and courses live in
  `src/main/resources/curriculum/curriculum.yaml`; readings, quizzes, project
  briefs and folder layouts live beside it in `content/` and `scaffolds/`.
  Progress, cards, quiz scores, practice entries and guide conversations live in
  PostgreSQL, keyed by course id.

### Code layout

Folders by feature, with strict layers inside each feature: a controller calls only
services, a service holds the rules, and a repository only reads and writes the database.
One feature uses another only through its service. `ArchitectureTest` checks this.

```
src/main/java/app/learning/
  curriculum/   YAML loader with validation (ids, stages, prerequisites, loops)
  content/      readings, quizzes, project briefs and scaffolds: loader with validation
  reading/      lesson pages and quiz grading; missed questions go to review
  project/      project space: IDE steps, the Claude Code launcher and the API guide chat
  progress/     course page, curriculum map, lesson and project completion, "what's next"
  review/       flashcards: review session, card editing, ReviewService, FlashcardRepository
  review/fsrs/  FSRS-6 scheduler (a port of py-fsrs), plain Java with no Spring
  practice/     practice log: controller, service, repository
  today/        the home page, built from the other features' services
  security/     single-user sign-in with lockout after 5 wrong passwords
  support/      Markdown + math rendering, small database and clock helpers
  web/          shared web pieces: values every page uses, 404 and 400 handling
src/main/resources/
  curriculum/curriculum.yaml
  curriculum/content/  one folder per course: lesson-NN.md, lesson-NN.yaml, project.yaml
  curriculum/scaffolds/ folder layouts and setup steps for each kind of project
  db/migration/        Flyway migrations
  templates/           Thymeleaf pages and htmx fragments
  static/              CSS, JS, and vendored htmx, Cytoscape.js, KaTeX
deploy/                Caddyfile and the backup script
scripts/               backup-now, restore, vendor-frontend, fsrs-reference
```

### Stack

Java 21, Spring Boot 4.2 (Web MVC, Security, JDBC, Flyway), PostgreSQL 16,
Thymeleaf, htmx 2, Cytoscape.js, KaTeX, commonmark-java, Docker Compose,
Caddy 2. Tests use JUnit 5, MockMvc and Testcontainers.

## Run it on the HP Elite 8300

These steps assume Debian 13 on the 8300, with key-only SSH and `ufw` already
set up. The app is reached over Tailscale, so nothing changes on the router:
no reserved address and no open port.

### 1. Install Docker

Follow Docker's guide for Debian (docs.docker.com, "Install Docker Engine on
Debian"), then check it works with `docker compose version`. To run Docker
without `sudo`, add your account to the `docker` group and log in again. That
group is as powerful as root, so keep it to your own account.

### 2. Join Tailscale

Install Tailscale from its own package source, so it updates with the rest of
the system:

```bash
sudo apt install -y curl
sudo mkdir -p --mode=0755 /usr/share/keyrings
curl -fsSL https://pkgs.tailscale.com/stable/debian/trixie.noarmor.gpg | \
  sudo tee /usr/share/keyrings/tailscale-archive-keyring.gpg >/dev/null
curl -fsSL https://pkgs.tailscale.com/stable/debian/trixie.tailscale-keyring.list | \
  sudo tee /etc/apt/sources.list.d/tailscale.list
sudo apt update
sudo apt install -y tailscale
sudo tailscale up
```

Open the link `tailscale up` prints and sign in. Then, in Tailscale's admin
page, choose **Disable key expiry** for the server, or it drops off the
tailnet every few months.

Note the server's Tailscale address and full name. You need both in step 3:

```bash
tailscale ip -4                                 # e.g. 100.64.0.10
tailscale status --json | grep -m1 '"DNSName"'  # e.g. "lab.tail1234.ts.net." (drop the last dot)
```

Caddy listens on the Tailscale address, so make Docker wait for it at boot.
Otherwise Caddy can start before the address exists and fail to listen:

```bash
sudo mkdir -p /etc/systemd/system/docker.service.d
sudo tee /etc/systemd/system/docker.service.d/wait-for-tailscale.conf <<'CONF'
[Unit]
After=tailscaled.service
Wants=tailscaled.service

[Service]
ExecStartPre=/bin/sh -c 'for i in $(seq 1 30); do ip -4 addr show tailscale0 | grep -q inet && exit 0; sleep 2; done; echo "tailscale0 has no address yet"'
CONF
sudo systemctl daemon-reload
sudo systemctl restart docker
```

### 3. Configure the app

The repository is private, so give the server a read-only deploy key
(repository **Settings > Deploy keys**, with write access left off) and clone
over SSH:

```bash
git clone git@github.com:apaulie/ClaudeCollage.git ~/ClaudeCollage
cd ~/ClaudeCollage
cp .env.example .env
chmod 600 .env
openssl rand -base64 32                         # paste as POSTGRES_PASSWORD
docker run --rm -it caddy:2-alpine caddy hash-password
                                                # paste as APP_PASSWORD_HASH, in single quotes
```

`caddy hash-password` asks for the password, so it stays out of your shell
history.

In `.env`, set:

- `BIND_ADDRESS` to the server's Tailscale address, such as `100.64.0.10`.
- `SITE_ADDRESS` to the server's full Tailscale name, such as
  `lab.tail1234.ts.net`. Use the name, not the address: a browser doesn't say
  which site it wants when it connects to a bare IP, and inside Docker Caddy
  can't tell which address was used, so the secure connection fails with
  `ERR_SSL_PROTOCOL_ERROR`.

Set `BACKUP_DIR` to a folder on the external drive (for example
`/mnt/backup/learning`) and make sure the drive mounts at boot (`/etc/fstab`).

### 4. Start it

```bash
docker compose up -d --build
docker compose ps               # db, app, caddy and backup should be running
docker compose logs -f app      # wait for "Started LearningApplication", then Ctrl+C
```

After changing `.env`, run `docker compose up -d` again. `docker compose
restart` keeps the old settings.

### 5. Trust Caddy's certificate once on each device

Caddy makes its own certificate authority for `tls internal`. Copy its root
certificate off the server:

```bash
docker compose cp caddy:/data/caddy/pki/authorities/local/root.crt ./caddy-root.crt
```

On an Arch-based desktop such as Omarchy, copy it over and add it to the
system's trusted authorities, then restart the browser:

```bash
scp <user>@lab:ClaudeCollage/caddy-root.crt ~/Downloads/
sudo trust anchor --store ~/Downloads/caddy-root.crt
```

On a phone, install it as a CA certificate in the security settings. If a
browser still warns, import it in the browser's own certificate settings as a
trusted authority.

Anything this authority signs is trusted by those devices, so keep the file
to your own machines. With Tailscale on, open `https://lab.tail1234.ts.net`
(your server's name) and sign in.

### Updating

```bash
git pull && docker compose up -d --build
```

Flyway applies any new database migrations at startup.

## Backups

The `backup` service writes a compressed `pg_dump` every night at
`BACKUP_TIME` (default 02:30) to `BACKUP_DIR`, and deletes dumps older than
`BACKUP_KEEP_DAYS` (default 30). Dumps are readable by their owner only.

```bash
scripts/backup-now.sh                                   # make one now
scripts/restore.sh backups/learning-2027-01-04_0230.dump # put one back (asks first)
```

## Project guide

Each project page offers the same guide two ways.

### With Claude Code (no API key)

**Download the launcher** on a project page and run it on your own computer:

```bash
bash ~/Downloads/interview-kit-guide.sh
```

It makes `~/projects/<folder>` and the project's empty folder layout, writes the
guide's instructions to `.claude/guide.md` (loaded from the folder's `CLAUDE.md`),
turns on the no-code guard below, opens your IDE, and starts Claude Code with an
opening prompt. Claude Code signs in with your Claude plan, so it uses the plan's
usage, not API billing. Running the script again updates the guide and the guard
and leaves your own `CLAUDE.md` alone. It needs Claude Code and `jq` installed,
and Claude Code signed in once. The script is built in `project/LauncherScript.java`.

### Built by hand: the no-code guard

The projects are meant to be advertised as built by hand, with AI used only as a
tutor. The guard has hard locks and a softer layer, and it's worth knowing which
is which.

| Guard | What it does | How strong |
| --- | --- | --- |
| File editing off | `.claude/settings.json` denies Claude Code's Edit, Write and NotebookEdit tools in the folder. | Hard lock |
| Shell allow-list | A `PreToolUse` hook (`.claude/hooks/no-code-shell.sh`) lets through only one plain read-only or test command at a time, such as `git status`, `ls`, `mvn test` or `pytest`. Pipes, redirects, chaining, `sed -i` and anything not on the list are blocked. Secret files such as `.env` stay unread. | Hard lock |
| Outside tools off | Another hook blocks every MCP tool in the folder. | Hard lock |
| No bypass mode | `permissions.disableBypassPermissionsMode` is `disable`, so `--dangerously-skip-permissions` doesn't switch the checks off. | Hard lock |
| Tutor rules | The guide's instructions and a "Project tutor" output style say never to write code: ask, hint, explain, and only when you're really stuck give the answer in plain words. | Strong steering, not a guarantee |
| Slip log | A `Stop` hook (`.claude/hooks/no-code-reply.sh`) checks each reply for a fenced code block. If it finds one, it writes the reply to `.claude/guide-slips.log` and asks the guide to take it back. | Catches slips, can't unshow one |
| In-page chat | The app removes every fenced code block from the API guide's replies before they're shown or saved (`project/CodeBlockFilter.java`). | Hard lock for code blocks |

What it can't promise: a reply can still slip a line of code in before the log
catches it, and nothing stops a separate Claude chat. Claude Code runs a folder's
hooks only after you trust the folder, so say yes when it asks. What backs up the
claim for an employer: small commits through the weekend, an empty slip log
(commit the `.claude` folder so anyone can see the guard was on), and explaining
any line in an interview. Official generators such as Spring Initializr, Vite's
templates and `dotnet new` are fine, as for any developer: they write the skeleton,
not your code.

The hook scripts and the output style are in `src/main/resources/launcher/`, and
`NoCodeGuardTest` runs them with bash and jq.

### In the page (Claude API)

Each course project also has a chat with Claude on its project page. It knows the
project's brief, milestones, folder layout and your IDE, and its instructions keep
it on that project: it asks, hints and explains instead of writing code, and
steers back when the talk drifts to something else. Any fenced code block in its
replies is removed before you see it. Each project keeps its own conversation;
**Start over** clears it.

**It needs your own Anthropic API key, and every message is paid API usage.** It is
off until you add a key.

1. Make an API key in the Claude Console (platform.claude.com). Set a monthly spend
   limit for the key's workspace there too.
2. Add it to `.env` on the server and restart:

   ```bash
   ANTHROPIC_API_KEY=sk-ant-...
   docker compose up -d
   ```

Settings in `.env`:

- `APP_CLAUDE_MODEL` (default `claude-opus-5-6`). This model needs the API
  organization's data retention to be the standard 30 days, which is the default.
- `APP_CLAUDE_DAILY_MESSAGES` (default 40): a cap on messages per day across all
  projects, so spending stays predictable. Each message is limited to 6,000
  characters, and only the last 40 messages of a conversation are sent with it.

How it calls the API: one request per message from the server, with effort set to
`medium`, prompt caching on (the project instructions are billed at the cached rate
after the first message), and server-side fallbacks on, so a message that Claude's
safety checks decline is retried on another model instead of failing. Messages you
send and the project brief go to Anthropic's API; nothing else in the app does.

The server needs to reach `api.anthropic.com` over HTTPS. The guide's instructions
are in `project/GuidePrompt.java`.

## Editing the curriculum

Edit `src/main/resources/curriculum/curriculum.yaml` and rebuild, or mount
your own copy without rebuilding: uncomment the `volumes` lines under `app`
in `docker-compose.yml` and set `APP_CURRICULUM=file:/config/curriculum.yaml`
in `.env`.

Each course gets one lesson per week ("Week 1", "Week 2", ...) unless you list
lesson titles yourself:

```yaml
  - id: tools
    number: 1
    stage: 1
    title: Tools of the trade
    weeks: 4
    project: Put three projects on GitHub with READMEs
    prerequisites: []
    lessons: [The shell, Shell scripting, Editors, Git]
```

The app checks the file at startup and stops with a list of every problem it
found: unknown or repeated ids, missing stages, prerequisites that don't exist,
point to a later stage or form a loop, and misspelled keys. Progress is stored
by course id and lesson number, so keep ids stable once you've started.

The prerequisite arrows in the file are a first draft and are meant to be
edited.

### Credit for earlier work

A `credit` block marks what's already done from work outside the app, with the
evidence. Credited lessons and projects count as done and show a **Credit**
badge with the note; their quizzes stay open as a check. `projectSoFar` only
notes what part of a project is done, with a **Partly done** badge, and the
project stays open.

```yaml
    credit:
      project: "Four repos on GitHub with READMEs merged, Dec 2026."
      lessons:
        1: "Daily Linux use; set up the HP 8300 over SSH."
      # everything: "Credits the whole course, lessons and project."
      # projectSoFar: "What's done so far, and what's left."
```

The app stops at startup if a credit names a lesson the course doesn't have,
gives no note, or credits a project on a course without one. Credit lives in
the file, so taking a line out takes the credit away; your own ticks and quiz
passes are kept in the database either way.

### Readings, quizzes and projects

Readings, quizzes and project briefs are files under
`src/main/resources/curriculum/content/`, one folder per course id. The format,
the rules the app checks at startup, and how readings are written are in
[docs/content-format.md](docs/content-format.md). Rebuild after editing them.

Written so far: every lesson of Stage 1's first course (Tools of the trade) and
the first four lessons of Discrete math and of Data structures and algorithms, plus
project briefs for all three Stage 1 courses. Other lessons show the course
materials and a note that the reading isn't written yet.

## Develop locally

You need Java 21, Maven and Docker.

```bash
docker run -d --name learning-db -p 127.0.0.1:5432:5432 \
  -e POSTGRES_DB=learning -e POSTGRES_USER=learning -e POSTGRES_PASSWORD=learning postgres:16-alpine
APP_PASSWORD=dev mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Open http://localhost:8080 and sign in as `ap` / `dev`. The `dev` profile
reloads templates, CSS and JS from disk and allows the session cookie over
plain HTTP.

### Tests, formatter and linter

```bash
mvn spotless:apply   # format the code
mvn verify           # formatter check, linter (Checkstyle), unit and integration tests
```

The code style rules are in `CLAUDE.md`; the ones a tool can check are in
`config/checkstyle.xml`.

- **Unit tests** (`*Test`): the FSRS scheduler, the curriculum and content
  loaders (including every real reading and quiz), quiz grading, Markdown and math
  rendering, and course status.
- **Integration tests** (`*IT`): the whole app against PostgreSQL in Docker
  via Testcontainers, covering sign-in, lockout, CSRF, security headers, the
  map data, lesson toggles, reviews, the practice log, quizzes and the project
  page. The project guide tests use a stand-in for Claude, so they never call the API.

The FSRS tests compare against values produced by the reference Python
implementation; `scripts/fsrs-reference.py` prints them.

### Front-end libraries

htmx, Cytoscape.js and KaTeX are copied into `src/main/resources/static/vendor`
by `scripts/vendor-frontend.sh` (versions are pinned at the top of the script
and listed in `vendor/VERSIONS.txt`). Run it again after changing a version.

## Security notes

- One account, set by `APP_USERNAME` and a bcrypt `APP_PASSWORD_HASH`.
  Five wrong passwords in 15 minutes pause sign-in for 15 minutes.
- CSRF protection on every form and htmx request.
- A strict Content Security Policy: scripts only from the app itself, no
  inline scripts, no outside requests. Styles allow inline attributes
  because KaTeX uses them.
- Markdown is rendered with raw HTML escaped and unsafe link schemes removed.
- Session cookie is `Secure`, `HttpOnly` and `SameSite=Strict`.
- The app runs as a non-root user; only Caddy has a host port, bound to the
  Tailscale address.
- The Anthropic API key, if you add one, lives only in `.env` on the server.
  The browser never sees it: the server calls the API, so the Content Security
  Policy still allows no outside requests from pages.

## Not built yet

- Readings for the rest of the curriculum (see "Readings, quizzes and projects")
- Project briefs for Stages 2 to 5
- Progress charts (hours per week, checkpoint scores)
- Worked problems with step-by-step reveal

## Credits

- [anthropic-java](https://github.com/anthropics/anthropic-sdk-java) (MIT), for the project guide
- FSRS scheduler ported from [py-fsrs](https://github.com/open-spaced-repetition/py-fsrs) (MIT)
- [htmx](https://htmx.org) (0BSD), [Cytoscape.js](https://js.cytoscape.org) (MIT),
  [KaTeX](https://katex.org) (MIT), [commonmark-java](https://github.com/commonmark/commonmark-java) (BSD-2-Clause)
- Course picks from [OSSU Computer Science](https://github.com/ossu/computer-science)
