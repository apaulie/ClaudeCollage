# Learning app

A private, self-hosted study app for working through a personal computer
science curriculum. It shows the whole plan as a map, tracks lessons and
projects, schedules flashcard reviews with the FSRS algorithm, and keeps a
practice log with Markdown and math.

It runs on a home server (an HP Elite 8300) and is reached only over
Tailscale, a private network built on WireGuard. Nothing is loaded from other
sites: the browser libraries are served by the app itself.

> **Screenshots:** not added yet. They'll come from the app running on the
> home server.

## What it does

| Page | What you see |
| --- | --- |
| **Today** | Three cards: the next lesson (with a "Mark lesson done" button), reviews due with a 7-day bar strip, and hours logged this week against the 6-hour goal. |
| **Map** | All 15 core courses in 5 stage columns, plus 4 optional courses, with prerequisite arrows. Courses are colored by status (grey, amber, green) and have different border styles, so status doesn't depend on color alone. Click a course to open it. Hovering lights up its arrows. A plain table of the same courses is below the map. |
| **Course** | Materials, length, what it needs, one checkbox per weekly lesson, the course project, hours logged and its flashcards. Checking a lesson updates the progress bar in place (htmx). |
| **Review** | One card at a time: question, *Show answer*, then *Again / Hard / Good / Easy*, each showing when the card comes back. Keys: Space shows the answer, 1 to 4 rate it. A 14-day strip shows upcoming reviews. |
| **Cards** | Add, edit and delete flashcards. Markdown and math work on both sides. |
| **Practice log** | Your written answer and the feedback on it, side by side, with live preview while you type. Minutes logged feed the Today view. |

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

    phone -- "Tailscale" --> caddy
    laptop -- "Tailscale" --> caddy
    desktop -- "Tailscale" --> caddy
    caddy -- "HTTP on the internal network" --> app
    app -- "JDBC" --> db
    backup -- "pg_dump" --> db
    backup --> drive
```

- **No public port for the app.** Caddy listens only on the server's Tailscale
  address. The app and database have no ports on the host at all.
- **Server-rendered pages.** Thymeleaf renders HTML; htmx swaps small pieces
  (a lesson row, the review card) without a page reload. The only JavaScript
  of our own is a little glue in `app.js` and the map in `map.js`.
- **Curriculum as a file.** Stages and courses live in
  `src/main/resources/curriculum/curriculum.yaml`. Progress, cards and practice
  entries live in PostgreSQL, keyed by course id.

### Code layout

Folders by feature, with strict layers inside each feature: a controller calls only
services, a service holds the rules, and a repository only reads and writes the database.
One feature uses another only through its service. `ArchitectureTest` checks this.

```
src/main/java/app/learning/
  curriculum/   YAML loader with validation (ids, stages, prerequisites, loops)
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

- **Unit tests** (`*Test`): the FSRS scheduler, the curriculum loader, Markdown
  and math rendering, and course status.
- **Integration tests** (`*IT`): the whole app against PostgreSQL in Docker
  via Testcontainers, covering sign-in, lockout, CSRF, security headers, the
  map data, lesson toggles, reviews and the practice log.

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

## Not built yet

- Tutor chat (whether to use the Claude API for it is still open)
- Progress charts (hours per week, checkpoint scores)
- Worked problems with step-by-step reveal
- Screenshots in this README

## Credits

- FSRS scheduler ported from [py-fsrs](https://github.com/open-spaced-repetition/py-fsrs) (MIT)
- [htmx](https://htmx.org) (0BSD), [Cytoscape.js](https://js.cytoscape.org) (MIT),
  [KaTeX](https://katex.org) (MIT), [commonmark-java](https://github.com/commonmark/commonmark-java) (BSD-2-Clause)
- Course picks from [OSSU Computer Science](https://github.com/ossu/computer-science)
