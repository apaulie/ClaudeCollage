## From typing commands to writing programs

Anything you can type at the prompt, you can save in a file and run again later. That file is a **shell script**. It's the same idea as a wiring checklist: once the steps are written down, you follow them the same way every time, and so can anyone else.

This lesson has two halves. First, how Bash scripts work, which is a small programming language with some odd rules. Second, **data wrangling**: using small text tools, joined with pipes, to pull answers out of files like logs.

You know Java, so the ideas (variables, ifs, loops, functions) will be familiar. The surprises are in the details, mostly around spaces and quotes.

## Your first script

```bash
#!/usr/bin/env bash

echo "Backing up notes for $USER"
cp -r ~/notes ~/notes-backup
echo "Done"
```

The first line is the **shebang** (from "hash-bang", `#!`). It tells the system which program should run this file. `/usr/bin/env bash` means "find bash on my PATH and use it", which works on both Arch and Debian.

Save it as `backup-notes.sh`, then:

```bash
chmod +x backup-notes.sh
./backup-notes.sh
```

`chmod +x` gives it execute permission, as in lesson 1. You could also run `bash backup-notes.sh` without the execute bit, since then you're running bash and handing it the file.

A `#` anywhere else starts a **comment**, which the shell ignores.

## Variables and quoting

```bash
project_name="claudecollage"
backup_folder="$HOME/backups/$project_name"

echo "Saving to $backup_folder"
```

Two rules trip up every Java programmer:

1. **No spaces around `=`.** `name = "x"` makes Bash run a program called `name` with the arguments `=` and `x`.
2. **Use `$` to read, not to set.** You set `project_name=...` but read `$project_name`.

All shell variables are text. There are no types.

Quoting is where most bugs live. The shell splits unquoted words at spaces, so a variable holding `my notes.txt` becomes two arguments, `my` and `notes.txt`.

```bash
file_name="my notes.txt"

rm $file_name      # tries to remove "my" and "notes.txt": wrong
rm "$file_name"    # removes "my notes.txt": right
```

The two kinds of quotes behave differently:

- **Double quotes** `"..."` keep spaces together but still replace variables: `"Hello $USER"` becomes `Hello apaulie`.
- **Single quotes** `'...'` keep everything exactly as written: `'Hello $USER'` stays `Hello $USER`.

The habit to build: **put double quotes around every variable**, `"$var"`, unless you have a reason not to.

> **Try it:** Run `greeting="hi there"`, then `echo '$greeting'`, `echo "$greeting"` and `printf '[%s]\n' $greeting`. The last one prints each argument in brackets, so you can see the unquoted variable split into two.

## Capturing a command's output

`$(command)` runs a command and drops its output into place. This is **command substitution**.

```bash
today=$(date +%Y-%m-%d)
file_count=$(ls ~/notes | wc -l)

echo "On $today you have $file_count notes"
```

It's like calling a method and using its return value, except the "return value" is whatever the command printed.

## Exit codes: did it work?

Every program ends with a number, its **exit code** (or **exit status**). Zero means success. Anything else means some kind of failure. Notice this is the opposite of Java's `true`/`false` habit: in the shell, 0 is the good one.

`$?` holds the exit code of the last command:

```bash
ls /etc > /dev/null
echo $?      # 0

ls /nope 2> /dev/null
echo $?      # 2 on most systems: not 0
```

`/dev/null` is a special file that throws away anything written to it. It's the shell's garbage chute.

You can chain on exit codes:

- `a && b` runs `b` only if `a` succeeded.
- `a || b` runs `b` only if `a` failed.

```bash
mkdir -p ~/backups && cp -r ~/notes ~/backups/
ping -c 1 lab > /dev/null || echo "The lab server is not answering"
```

> **Try it:** Run `true; echo $?` and `false; echo $?`. (`true` and `false` are real programs that do nothing but exit 0 and 1.) Then try `false && echo yes` and `false || echo no`.

## If, for and while

```bash
if [[ -f "$HOME/.bashrc" ]]; then
    echo "You have a .bashrc"
else
    echo "No .bashrc yet"
fi
```

`if` runs a command and checks its exit code. `[[ ... ]]` is Bash's test command. Some tests you'll use:

| Test | True when |
|---|---|
| `-f path` | path is a regular file |
| `-d path` | path is a directory |
| `-z "$text"` | text is empty |
| `"$a" == "$b"` | the strings match |
| `$x -lt 10` | number x is less than 10 (also `-gt`, `-eq`, `-le`, `-ge`, `-ne`) |

The spaces inside `[[ ` and ` ]]` are required. `[[-f file]]` fails.

A `for` loop goes over a list of words:

```bash
for log_file in /var/log/*.log; do
    echo "Found $log_file"
done
```

`*.log` is a **glob**: the shell expands it into every matching file name before the loop starts.

A `while` loop runs while a command succeeds. Its most common use is reading a file line by line:

```bash
while read -r server_name; do
    echo "Checking $server_name"
done < servers.txt
```

`read -r` reads one line into a variable (`-r` keeps backslashes as they are). The `< servers.txt` at the end feeds the whole loop from that file.

## Functions and arguments

```bash
greet_user() {
    local user_name="$1"
    echo "Hello, $user_name"
}

greet_user "Paulie"
```

A function is called like a command, with arguments after it and no parentheses. Inside, `$1` is the first argument, `$2` the second, and so on. `local` keeps the variable inside the function, like a local variable in a Java method. Without it, the variable is global.

Scripts get their arguments the same way:

- `$1`, `$2`, ...: each argument.
- `$#`: how many there are.
- `"$@"`: all of them, each kept as a separate word. Always quote it.
- `$0`: the script's own name.

```bash
#!/usr/bin/env bash

if [[ $# -eq 0 ]]; then
    echo "Usage: $0 FILE..." >&2
    exit 1
fi

for file_path in "$@"; do
    line_count=$(wc -l < "$file_path")
    echo "$file_path: $line_count lines"
done
```

`>&2` sends the usage message to standard error, where error messages belong. `exit 1` ends the script with a failure code, so whatever called it knows it didn't work.

> **Try it:** Save the script above as `count-lines.sh`, make it executable, and run it with no arguments, then with `~/.bashrc /etc/hostname`. Run `echo $?` after each.

## Safety settings: set -euo pipefail

By default, Bash keeps going after a command fails. In a script that deletes or copies things, that's dangerous. Put this line right after the shebang:

```bash
set -euo pipefail
```

- `-e`: stop the script as soon as a command fails.
- `-u`: treat a variable that was never set as an error, instead of quietly using an empty string.
- `-o pipefail`: a pipeline fails if *any* step fails, not only the last one.

Why `-u` matters: imagine `rm -rf "$build_folder/"` where you misspelled the variable name. Without `-u`, it becomes `rm -rf "/"`. With `-u`, the script stops with an error.

Think of it as a breaker that trips at the first fault, instead of letting the rest of the circuit run on a short.

## Data wrangling: answers from text

Most data you'll handle on a server is text: logs, config files, CSV exports. The shell has a set of small tools that each do one thing to lines of text. Joined with pipes, they answer surprisingly hard questions.

| Tool | What it does |
|---|---|
| `grep PATTERN` | keeps lines that match |
| `grep -v PATTERN` | keeps lines that don't match |
| `grep -i`, `grep -c` | ignore case; count matching lines |
| `head -n 5`, `tail -n 5` | first or last 5 lines |
| `tail -f file` | keep showing new lines as they're added |
| `wc -l` | count lines |
| `sort`, `sort -n`, `sort -r` | sort as text, as numbers, reversed |
| `uniq` | collapse repeated *neighbouring* lines |
| `uniq -c` | the same, with a count in front of each |
| `cut -d' ' -f1` | keep field 1, splitting on spaces |
| `sed 's/old/new/'` | find and replace on each line |

One gotcha: `uniq` only merges lines that sit next to each other. So you almost always `sort` first. `sort | uniq -c | sort -rn` is a pattern you'll type many times: count each distinct line, then list the most common first.

`sed` is a stream editor. The `s/old/new/` command replaces the first match on each line; add `g` (`s/old/new/g`) to replace all of them. Use `sed -E` to get modern regular expressions, where `(...)` groups and `\1` refers back to the first group.

## A worked example: who keeps knocking?

Here is a made-up SSH log, `auth.log`, of the kind your server writes:

```
Dec 28 03:12:01 lab sshd[811]: Failed password for root from 203.0.113.9 port 50122 ssh2
Dec 28 03:12:05 lab sshd[811]: Failed password for root from 203.0.113.9 port 50130 ssh2
Dec 28 03:14:44 lab sshd[830]: Failed password for invalid user admin from 198.51.100.4 port 40001 ssh2
Dec 28 08:02:10 lab sshd[902]: Accepted publickey for apaulie from 100.64.0.2 port 51515 ssh2
Dec 28 09:30:00 lab sshd[950]: Failed password for root from 203.0.113.9 port 50201 ssh2
```

Question: which addresses fail to log in most often?

Build the answer one step at a time, checking the output after each pipe:

```bash
grep "Failed password" auth.log
```

That keeps the four failure lines.

```bash
grep "Failed password" auth.log | sed -E 's/.* from ([0-9.]+) port .*/\1/'
```

The `sed` matches the whole line, captures the address after "from" in a group, and replaces the line with just that group. Now you have one address per line.

```bash
grep "Failed password" auth.log \
    | sed -E 's/.* from ([0-9.]+) port .*/\1/' \
    | sort \
    | uniq -c \
    | sort -rn
```

Output:

```
      3 203.0.113.9
      1 198.51.100.4
```

A backslash at the end of a line continues the command on the next line, which keeps long pipelines readable.

The method matters more than the exact commands: start with the raw data, add one tool, look, add the next. Like testing a panel one circuit at a time instead of energizing everything at once.

> **Try it:** Paste the five log lines into `auth.log` with your editor, then build the pipeline one stage at a time. Afterwards, change it to count failures per user name instead (hint: the user is the word before "from").

On a recent Debian server, the real SSH log most likely lives in the systemd journal rather than a file; lesson 3 shows how to read it with `journalctl`.

## find and xargs

`grep` searches *inside* files. `find` searches for files by name, type, size or age:

```bash
find ~/projects -name "*.java"
find ~/projects -type d -name target
find /var/log -name "*.log" -mtime -1
```

The last one means "changed less than one day ago".

Often you want to *do* something to every file found. `xargs` takes lines from its input and turns them into arguments for another command:

```bash
find ~/projects -name "*.java" | xargs wc -l
```

That counts lines in every Java file. File names with spaces break this simple form, so the safe version uses a null character between names:

```bash
find ~/projects -name "*.java" -print0 | xargs -0 wc -l
```

`find` can also run a command itself with `-exec`:

```bash
find ~/projects -name "*.class" -exec rm {} +
```

`{}` stands for the found files, and `+` means "pass as many as fit in one command". Run it without `-exec ...` first to see what it would delete.

> **Try it:** Run `find ~ -maxdepth 2 -type f -name "*.md" | wc -l` to count Markdown files near the top of your home folder. Then use `-print0 | xargs -0 grep -l TODO` to list which of them contain "TODO".

## Putting it together

Here is a small script that uses most of this lesson. It reports the busiest failed-login addresses from any log file you give it:

```bash
#!/usr/bin/env bash
set -euo pipefail

show_usage() {
    echo "Usage: $0 LOG_FILE [HOW_MANY]" >&2
}

if [[ $# -lt 1 ]]; then
    show_usage
    exit 1
fi

log_file="$1"
how_many="${2:-5}"

if [[ ! -f "$log_file" ]]; then
    echo "No such file: $log_file" >&2
    exit 1
fi

grep "Failed password" "$log_file" \
    | sed -E 's/.* from ([0-9.]+) port .*/\1/' \
    | sort \
    | uniq -c \
    | sort -rn \
    | head -n "$how_many"
```

`${2:-5}` means "use `$2`, or 5 if it's missing". That's a default value, like an overloaded method with a default argument.

One edge to know: if the log has no failures, `grep` exits with 1, and with `set -euo pipefail` the script stops there with that code. For a report like this that's acceptable, but it's worth knowing why a script "fails" on an empty result.

## Key terms

- **Shell script**: a file of shell commands run as a program.
- **Shebang (`#!`)**: the first line, naming the program that runs the script.
- **Quoting**: `"..."` keeps spaces together and expands variables; `'...'` keeps text exactly.
- **Command substitution (`$(...)`)**: replaces itself with a command's output.
- **Exit code**: the number a program ends with; 0 means success.
- **`&&` / `||`**: run the next command only on success / only on failure.
- **Glob**: a pattern like `*.log` that the shell expands into file names.
- **`$1`, `$#`, `"$@"`**: one argument, how many arguments, all arguments.
- **`set -euo pipefail`**: stop on errors, unset variables and failed pipe steps.
- **Data wrangling**: reshaping text data into an answer with small tools.
- **Regular expression**: a pattern language for matching text, used by grep and sed.
- **xargs**: turns input lines into arguments for another command.

## Going further

- MIT, *The Missing Semester of Your CS Education*, lecture 2, "Shell Tools and Scripting", and lecture 4, "Data Wrangling", cover these two halves with live examples.
- The **GNU Bash Reference Manual**, chapters on "Shell Parameters", "Conditional Constructs" and "The Set Builtin", is the exact reference.
- ShellCheck (`shellcheck script.sh`, in both Arch and Debian repos) reads a script and points out quoting mistakes and other common bugs. Run it on every script you write.
