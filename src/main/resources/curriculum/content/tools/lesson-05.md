## Programs that are running

A program sitting on the disk is just a file. When you run it, the system loads it into memory and starts it going. That running copy is a **process**.

Think of a recipe card and a meal being cooked. The card (the program file) sits in a drawer. Each time someone cooks from it, that's a separate meal in progress (a process). Two people can cook the same recipe at once: one program, two processes.

Every process gets a number, its **process ID** or **PID**. The system uses the PID to keep track of it, and so do you when you want to check on it or stop it.

## Looking at processes

```bash
ps aux
```

`ps` lists processes. `aux` means "all users' processes, with details." The columns that matter most:

| Column | Meaning |
|---|---|
| `USER` | who the process runs as |
| `PID` | its ID number |
| `%CPU`, `%MEM` | how much processor and memory it's using |
| `STAT` | its state: `R` running, `S` sleeping (waiting for something), `Z` zombie (finished, not yet cleaned up) |
| `COMMAND` | what was run |

The list is long, so filter it:

```bash
ps aux | grep java
pgrep -a java
```

`pgrep -a java` prints the PID and full command of every process whose name matches `java`, without the extra `grep` line that the first version also catches.

For a live view that refreshes every couple of seconds, use `top`, or `htop` if it's installed (it's friendlier, with colors and arrow-key scrolling). Press `q` to quit either one.

> **Try it:** Run `sleep 600 &` to start a process in the background. Find it with `pgrep -a sleep`. Then run `ps -o pid,ppid,stat,cmd -p` followed by its PID. What state is it in, and why does that state make sense for `sleep`?

## Parents and children

Every process is started by another process, its **parent**. When you type `ls` in Bash, Bash is the parent and `ls` is the **child**. The `PPID` column (parent PID) shows the link.

Follow the parents back far enough and you always reach PID 1, the first process the system starts at boot. On Debian and Arch, PID 1 is **systemd**. Everything else descends from it, like a family tree (lesson 8 of Interview core, if you've read it).

```bash
pstree -p | head -20
```

`pstree` draws that tree. You'll see `systemd` at the top and your shell somewhere under `sshd` or your terminal.

This matters for one practical reason: when a parent ends, its children often end too. That's why closing an SSH connection kills the programs you started in it, and why lesson 3 used `tmux` to keep them alive.

## Exit codes and signals, revisited

Two things from earlier lessons are really about processes:

- **Exit code** (lesson 2): the number a process hands back to its parent when it finishes. 0 means it worked.
- **Signals** (lesson 3): short messages sent to a running process, like SIGTERM ("please shut down") or SIGKILL ("stop now").

The polite order for stopping something:

```bash
kill 4821
sleep 5
kill -9 4821
```

SIGTERM first, which lets the program save its work and close files. Only if it's still there after a few seconds, SIGKILL. A well-written service catches SIGTERM and shuts down cleanly; a database that's SIGKILLed mid-write may have to repair itself on the next start.

## Daemons: programs with no one watching

Most programs you run finish and hand you back the prompt. Some are meant to run all the time in the background, waiting for work: the SSH server waits for logins, a web server waits for requests, Docker waits for commands. A background program like that is a **daemon** (say "demon"). Many daemon names end in `d`: `sshd`, `dockerd`, `systemd-journald`.

A daemon needs someone to:

- start it when the computer boots,
- restart it if it crashes,
- stop it cleanly at shutdown,
- keep its logs somewhere.

On modern Linux, that someone is systemd. A daemon that systemd manages is called a **service**.

## systemd units

systemd describes everything it manages in small text files called **units**. A unit file ending in `.service` describes a service. Here's what Debian's SSH unit boils down to:

```ini
[Unit]
Description=OpenBSD Secure Shell server
After=network.target

[Service]
ExecStart=/usr/sbin/sshd -D
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

This format (sections in `[brackets]`, then `key=value` lines) is called INI. Read it section by section:

| Section | Key | Meaning |
|---|---|---|
| `[Unit]` | `Description` | a human-readable name |
| | `After` | start this after the network is up |
| `[Service]` | `ExecStart` | the exact command to run |
| | `Restart=on-failure` | if it crashes, start it again |
| `[Install]` | `WantedBy` | when "enabled", start it as part of normal boot |

You can see any unit's file with `systemctl cat ssh`. (On Arch the unit is called `sshd`.)

## systemctl: the control panel

`systemctl` is how you talk to systemd. Think of it as the control panel for every service on the machine:

| Command | What it does |
|---|---|
| `systemctl status ssh` | is it running? its PID, memory and last few log lines |
| `sudo systemctl start ssh` | start it now |
| `sudo systemctl stop ssh` | stop it now |
| `sudo systemctl restart ssh` | stop, then start |
| `sudo systemctl enable ssh` | start it automatically at every boot |
| `sudo systemctl disable ssh` | don't start it at boot |
| `systemctl --failed` | list every unit that has failed |
| `systemctl list-units --type=service` | list every service systemd knows |

The difference between **start** and **enable** trips up everyone at first:

| | Running right now? | Starts after a reboot? |
|---|---|---|
| `start` | yes | no |
| `enable` | no, not by itself | yes |
| `enable --now` | yes | yes |

It's like a light switch versus a timer on the light. `start` flips it on now. `enable` sets it to come on every morning. You usually want both, which is `sudo systemctl enable --now NAME`.

> **Try it:** On the 8300, run `systemctl status ssh` and find the PID, the "Active:" line and how long it's been running. Then run `systemctl --failed`. Is anything failed? Finally run `systemctl is-enabled docker`.

## A service of your own

You don't need `sudo` to practice. systemd also runs a separate manager for your own user, and `systemctl --user` talks to it. Your own units go in `~/.config/systemd/user/`.

Say you have a script, `~/bin/tidy-downloads.sh`, that deletes files in `~/Downloads` older than 30 days:

```bash
#!/usr/bin/env bash
set -euo pipefail

find "$HOME/Downloads" -type f -mtime +30 -print -delete
```

(`-print` lists each file before `-delete` removes it, so the log shows what went.) A service for it goes in `~/.config/systemd/user/tidy-downloads.service`:

```ini
[Unit]
Description=Delete downloads older than 30 days

[Service]
Type=oneshot
ExecStart=%h/bin/tidy-downloads.sh
```

Two new things:

- `Type=oneshot` means "this runs, does its job, and exits." That's different from a daemon like SSH, which is meant to keep running. systemd waits for a oneshot to finish and counts a non-zero exit code as a failure.
- `%h` is systemd's way of writing your home folder. Unit files don't understand `~` or `$HOME`.

Load it and run it by hand:

```bash
systemctl --user daemon-reload
systemctl --user start tidy-downloads.service
systemctl --user status tidy-downloads.service
journalctl --user -u tidy-downloads.service
```

`daemon-reload` tells systemd to re-read unit files after you add or change one. Forgetting it is the most common reason "my change didn't do anything."

Anything the script prints goes to the journal, so `journalctl` shows exactly what it deleted and when.

## Timers: run it on a schedule

A oneshot service runs when you start it. To run it on a schedule, add a **timer** unit with the *same name* and the ending `.timer`. systemd pairs them up by name.

`~/.config/systemd/user/tidy-downloads.timer`:

```ini
[Unit]
Description=Tidy downloads every Sunday morning

[Timer]
OnCalendar=Sun 09:00
Persistent=true

[Install]
WantedBy=timers.target
```

| Key | Meaning |
|---|---|
| `OnCalendar` | when to fire, as a calendar time |
| `Persistent=true` | if the computer was off at that time, run it at the next boot |
| `WantedBy=timers.target` | when enabled, the timer starts at boot |

Notice you **enable the timer, not the service**. The timer's job is to start the service at the right moment:

```bash
systemctl --user daemon-reload
systemctl --user enable --now tidy-downloads.timer
systemctl --user list-timers
```

`list-timers` shows each timer, when it last fired and when it fires next. It's the quickest check that your schedule means what you think it means.

Some `OnCalendar` examples:

| Written | Means |
|---|---|
| `daily` | every day at midnight |
| `*-*-* 02:30` | every day at 2:30 AM |
| `Mon..Fri 07:00` | weekdays at 7 AM |
| `Sun 09:00` | Sundays at 9 AM |
| `*-*-01 00:00` | the first of every month |
| `hourly` | at the top of every hour |

The `*-*-*` part is year-month-day, with `*` meaning "any". To check a schedule before using it, ask systemd to explain it:

```bash
systemd-analyze calendar "Mon..Fri 07:00"
```

It prints the normalized form and the next time it will fire.

> **Try it:** Run `systemd-analyze calendar` on three schedules: `daily`, `*-*-* 02:30` and `Sat,Sun 10:00`. Check that each "Next elapse" line is when you expected.

One catch with `--user` units: they only run while you're logged in, unless you turn on **lingering** for your user (`sudo loginctl enable-linger apaulie`), which keeps your user manager running after you log out. On a server where nobody stays logged in, that matters. System-wide units in `/etc/systemd/system/` (managed with `sudo systemctl`, no `--user`) don't have that catch.

## Timers versus cron

Before systemd, the standard way to schedule jobs was **cron**, and you'll still see it everywhere. A cron job is one line in a file called a crontab:

```text
30 2 * * * /home/apaulie/bin/tidy-downloads.sh
```

The five fields are minute, hour, day of month, month and day of week, so this means 2:30 AM every day.

| | cron | systemd timer |
|---|---|---|
| Setup | one line | two small files |
| Logs | you arrange them yourself | automatic, in `journalctl` |
| Missed runs while the machine was off | skipped | can catch up with `Persistent=true` |
| See the next run time | not built in | `systemctl list-timers` |
| Failures | easy to miss | shown by `systemctl --failed` |

For a home server you want to trust, timers are worth the extra file. Knowing cron still helps, because plenty of servers, containers and older guides use it.

## When a service won't start

A short checklist, in order:

1. `systemctl status NAME`: read the "Active:" line and the last log lines it shows. Often the error is right there.
2. `journalctl -u NAME -n 50`: the last 50 lines, for the full story.
3. Run the `ExecStart` command yourself, by hand, as the same user. If it fails there too, the problem is the program, not systemd.
4. Did you run `daemon-reload` after editing the unit file?
5. Check paths: unit files need full paths (`/usr/bin/...` or `%h/...`), not `~`.

## Key terms

- **Process:** a running copy of a program.
- **PID / PPID:** a process's ID number / its parent's ID number.
- **Daemon:** a background program that runs all the time, waiting for work.
- **systemd:** PID 1 on Debian and Arch; it starts, watches and stops services.
- **Unit:** a systemd config file describing one thing it manages, such as a `.service` or `.timer`.
- **Start / enable:** run it now / run it automatically at boot.
- **Oneshot service:** a service that runs a job and exits, instead of staying up.
- **Timer:** a unit that starts the service with the same name on a schedule.
- **`OnCalendar`:** the timer setting that says when it fires.
- **cron:** the older, one-line way to schedule jobs.

## Going further

- The Arch Wiki pages "systemd", "systemd/User" and "systemd/Timers": clear, with many examples, and they apply to Debian too.
- `man systemd.service`, `man systemd.timer` and `man systemd.time` (the last one explains every `OnCalendar` format) are already on your machines.
- MIT, *The Missing Semester of Your CS Education*, lecture 5, "Command-line Environment", covers jobs, signals and background processes with live examples.
