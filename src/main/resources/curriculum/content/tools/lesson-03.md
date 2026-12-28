## The tools around the code

Writing code is only part of the job. The rest is editing it quickly, reaching other machines, keeping long jobs running, and finding out why something broke. None of these tools are hard; the payoff comes from using them daily until they're automatic.

## Why learn a keyboard-driven editor

You'll spend more time *changing* code than writing it fresh: jumping to a line, swapping a word, deleting the inside of a string. A **keyboard-driven editor** lets you do those jobs without reaching for the mouse, using short key commands.

The most widespread is **Vim**, and its modern fork **Neovim** (`nvim`, which Omarchy ships ready to use). It's on almost every server you'll SSH into, and most IDEs offer a Vim mode, so the skill carries over.

## Modes: the big idea in Vim

In most editors, pressing a letter types that letter. In Vim, what a key does depends on the **mode** you're in. That's called **modal editing**.

| Mode | How you get there | What keys do |
|---|---|---|
| **Normal** | `Esc` | move around and give commands |
| **Insert** | `i` (before cursor), `a` (after), `o` (new line below) | type text |
| **Visual** | `v` (characters), `V` (lines) | select text |
| **Command-line** | `:` | type commands like save and quit |

The analogy: Normal mode is like holding a tool, and Insert mode is like holding a pen. You pick up the pen only when you have something to write, then put it down again with `Esc`.

Saving and quitting happen from Command-line mode:

- `:w` saves (writes).
- `:q` quits. Vim refuses if you have unsaved changes.
- `:wq` saves and quits.
- `:q!` quits and throws your changes away.

If you ever get "stuck" in Vim, press `Esc` a couple of times, then type `:q!` and Enter.

> **Try it:** Run `vimtutor` (or `nvim +Tutor` in Neovim). It's a 30-minute guided lesson inside the editor itself. Do the first two parts today.

## Motions and operators

In Normal mode, keys are a small language. **Motions** move the cursor:

- `h j k l`: left, down, up, right.
- `w` / `b`: next word / back a word. `e`: end of word.
- `0` / `$`: start / end of the line.
- `gg` / `G`: top / bottom of the file. `42G`: line 42.
- `f(`: jump to the next `(` on this line.

**Operators** do something to text:

- `d`: delete. `c`: change (delete, then go to Insert mode). `y`: yank (copy).
- `p`: paste after the cursor. `u`: undo. `Ctrl-r`: redo.

The trick is that you combine them: **operator + motion**. `dw` deletes to the next word. `d$` deletes to the end of the line. `y3j` copies this line and the three below. Doubling an operator acts on the whole line: `dd` deletes a line, `yy` copies one. A number in front repeats: `3dd` deletes three lines.

Then there are **text objects**, which name a chunk of text around the cursor. `i` means "inside" and `a` means "around":

- `ci"`: change inside the quotes. With the cursor anywhere in `"hello world"`, it deletes `hello world` and puts you in Insert mode between the quotes.
- `di(`: delete everything inside the parentheses.
- `daw`: delete a word and the space after it.

Finally `.` repeats your last change. Change one word with `ciw`, type the new word, press `Esc`, then move to the next one and press `.`.

Searching: `/word` then Enter jumps to the next match, `n` goes to the following one, and `:%s/old/new/g` replaces every match in the file (the same `s` as `sed`).

> **Try it:** Open a Java file from one of your projects in `nvim`. Find a string literal, put the cursor inside it, and press `ci"`. Type new text and press `Esc`. Then press `u` to undo it. Next, try `dd` on a line, move down, and `p` to paste it back.

## IDE features worth knowing

An **IDE** (integrated development environment) such as IntelliJ IDEA or VS Code bundles an editor with tools that understand your code. Whichever you use, learn these features, because they save more time than any keystroke:

- **Go to definition** and **find usages**: jump from a method call to the method, or list every place it's called.
- **Rename symbol**: rename a variable or method everywhere it's used, safely, instead of find-and-replace.
- **Quick fixes and refactorings**: extract a method, add a missing import, introduce a variable.
- **The built-in debugger** (below) and **running tests** with one key.

Neovim gets many of these through **LSP** (the Language Server Protocol): the same "code brain" an IDE uses, run as a separate program that any editor can talk to.

## Dotfiles and aliases

Most command-line tools read their settings from plain text files in your home folder whose names start with a dot, like `~/.bashrc`, `~/.gitconfig` or `~/.config/nvim/`. These are **dotfiles**. Because they're hidden, use `ls -a` to see them.

`~/.bashrc` runs every time you open an interactive Bash shell. It's where you put settings you want every time:

```bash
export EDITOR=nvim

alias ll='ls -lh'
alias gs='git status'
alias lab='ssh apaulie@lab'
```

An **alias** is a short name for a longer command. After adding these, run `source ~/.bashrc` to load the changes into the shell you have open, or just open a new terminal.

Keeping dotfiles in a Git repository sets up a new machine in minutes, which pays off with three machines.

> **Try it:** Add `alias ll='ls -lh'` to the end of your `~/.bashrc` with your editor, run `source ~/.bashrc`, then run `ll`. Run `alias` with no arguments to list every alias you have.

## SSH and keys

**SSH** (Secure Shell) gives you a shell on another computer over an encrypted connection. You already use `ssh apaulie@lab`. Here is what's going on under it.

A **password** login sends a shared secret every time. A **key** login uses a pair of files instead:

- The **private key** (for example `~/.ssh/id_ed25519`) stays on your machine and never leaves it.
- The **public key** (`~/.ssh/id_ed25519.pub`) is copied to the server, into `~/.ssh/authorized_keys`.

When you connect, the server sends a challenge that only the private key can answer correctly. The private key itself never crosses the network.

The analogy: the public key is a padlock you hand out freely, and the private key is the only key that opens it. Anyone can put your padlock on a door; only you can open it.

```bash
ssh-keygen -t ed25519 -C "thinkpad"
ssh-copy-id apaulie@lab
```

The first makes a key pair (give it a passphrase, so a stolen laptop doesn't mean a stolen key). The second logs in once and installs the public key on the server. One catch: your server has password login turned off, so `ssh-copy-id` from a brand-new machine can't get in. Instead, copy the new machine's `.pub` line and add it to `~/.ssh/authorized_keys` on the server from a machine that can already log in.

An **SSH config file** at `~/.ssh/config` saves you typing:

```
Host lab
    HostName lab
    User apaulie
    IdentityFile ~/.ssh/id_ed25519
```

Now `ssh lab` is enough, and tools built on SSH, like `scp lab:notes.txt .` (copy a file from the server) and Git, use the same settings.

> **Try it:** Run `ls -l ~/.ssh`. Notice the private key is `-rw-------`: only you may read it. SSH refuses to use a private key that others can read. Then add a `Host lab` block to `~/.ssh/config` and connect with `ssh lab`.

## tmux: sessions that survive

When an SSH connection drops, every program in that shell stops, which hurts mid-build or mid-migration.

**tmux** (terminal multiplexer) runs your shells inside a **session** on the server, separate from your connection. You can **detach** from it, close your laptop, reconnect later, and **attach** again to find everything still running.

```bash
tmux new -s work
tmux ls
tmux attach -t work
```

Inside tmux, commands start with a **prefix** key, `Ctrl-b` by default, then a second key:

| Keys | Action |
|---|---|
| `Ctrl-b d` | detach (session keeps running) |
| `Ctrl-b c` | new window (like a tab) |
| `Ctrl-b n` / `p` | next / previous window |
| `Ctrl-b %` / `"` | split the pane side by side / top and bottom |
| `Ctrl-b` arrow | move between panes |

It's like leaving a machine running in the shop over break instead of shutting it off.

> **Try it:** SSH to your server, run `tmux new -s practice`, then start `top`. Press `Ctrl-b d` to detach, log out, log back in, and run `tmux attach -t practice`. `top` is still there. Quit it with `q` and type `exit` to end the session.

## Jobs and signals

Within one shell you can also juggle programs. A program you start is a **job**. The shell controls jobs with **signals**: short messages the system delivers to a running program.

| Keys or command | Signal | Effect |
|---|---|---|
| `Ctrl-C` | SIGINT | ask the program to stop (interrupt) |
| `Ctrl-Z` | SIGTSTP | pause it and give you the prompt back |
| `kill PID` | SIGTERM | ask a program to shut down cleanly |
| `kill -9 PID` | SIGKILL | stop it immediately; it can't refuse or clean up |

After `Ctrl-Z`, the job is paused, not gone:

- `jobs` lists your jobs.
- `fg` brings the latest one back to the foreground.
- `bg` lets it keep running in the background.
- Ending a command with `&`, like `long-task &`, starts it in the background from the start.

To find a program's **PID** (process ID), use `ps aux | grep name` or `pgrep name`.

Reach for `kill -9` last: it's cutting the power instead of pressing stop.

> **Try it:** Run `sleep 300`, press `Ctrl-Z`, then `jobs`. Run `bg`, then `jobs` again: it's now "Running". Bring it back with `fg` and stop it with `Ctrl-C`.

## Debugging: read the error first

When something breaks, the most useful debugging step is the one people skip: **read the whole error message**, slowly, from the top.

A Java **stack trace** reads like this:

```
Exception in thread "main" java.lang.NullPointerException:
    Cannot invoke "String.length()" because "customerName" is null
    at InvoiceFormatter.formatHeader(InvoiceFormatter.java:42)
    at InvoiceService.printInvoice(InvoiceService.java:18)
    at Main.main(Main.java:9)
```

The first line says *what* went wrong. The first `at` line says *where*: file and line. The lines below show how the program got there, like tracing a circuit back from the dead device to the panel. Start at the top line in your own code.

## printf debugging and logs

The oldest method still works: print what the program is doing and compare it with what you expected. That's **printf debugging**.

```java
public BigDecimal calculateTotal(List<LineItem> lineItems) {
    BigDecimal runningTotal = BigDecimal.ZERO;

    for (LineItem lineItem : lineItems) {
        runningTotal = runningTotal.add(lineItem.price());
        System.err.println("after " + lineItem.name() + ": " + runningTotal);
    }

    return runningTotal;
}
```

Printing to `System.err` keeps debug lines out of normal output (lesson 1's stdout vs stderr). Remove them when done.

In a real application, use **logging** instead. A logger (such as SLF4J in Spring Boot) writes messages with a **level**: `DEBUG`, `INFO`, `WARN`, `ERROR`. You can turn levels up or down without changing code, and the messages carry a time stamp. Logs are printf debugging that stays in the code on purpose.

## A debugger: breakpoints and stepping

A **debugger** pauses a running program so you can look inside. Every IDE has one, and for Java it's the quickest way to understand a confusing bug.

- A **breakpoint** marks a line. When the program reaches it, it pauses.
- While paused, you can see every variable's current value.
- **Step over** runs the current line and pauses on the next one.
- **Step into** goes inside the method called on this line.
- **Step out** finishes the current method and pauses where it returns.
- **Resume** runs until the next breakpoint.

printf debugging is a meter on one point. A debugger freezes the whole panel mid-cycle so you can check every point.

> **Try it:** In your IDE, set a breakpoint inside a loop in one of your Java projects and run it with Debug. When it stops, find the variables panel, then step over a few lines and watch the values change.

## journalctl: the system's logs

On Linux systems that use **systemd** (both Debian and Arch do), services write their logs to the **journal**. You read it with `journalctl`:

```bash
journalctl -u ssh
journalctl -u ssh --since "1 hour ago"
journalctl -f
journalctl -b -p err
journalctl -u docker -n 50 --no-pager
```

- `-u NAME` shows one service (a **unit**). On Debian the SSH service is `ssh`; on Arch it's `sshd`.
- `--since` limits by time.
- `-f` follows new lines as they arrive, like `tail -f`.
- `-b -p err` shows only errors since the last boot.
- `-n 50` shows the last 50 lines.

Pair it with `systemctl status NAME`, which shows whether a service is running and its last few log lines. You may need `sudo` or membership in the `adm` or `systemd-journal` group to see every service's logs.

> **Try it:** On your server, run `systemctl status ssh` and then `journalctl -u ssh --since today`. Find the line for your own login (it'll say "Accepted publickey"). Pipe it through `grep Accepted` to filter.

## Key terms

- **Modal editing**: keys mean different things depending on the editor's mode (Vim).
- **Normal / Insert mode**: Vim's mode for commands / for typing text.
- **Motion / operator / text object**: where to move, what to do, which chunk (`ci"`).
- **IDE**: an editor bundled with code-aware tools like refactoring and a debugger.
- **LSP**: a protocol that gives any editor IDE-style code understanding.
- **Dotfiles**: hidden settings files in your home folder, such as `~/.bashrc`.
- **Alias**: a short name for a longer command.
- **SSH key pair**: a private key you keep and a public key the server holds.
- **SSH config**: `~/.ssh/config`, short names and settings for hosts.
- **tmux session**: shells that keep running on the server when you disconnect.
- **Job / signal**: a program started from your shell / a message that stops, pauses or ends it.
- **PID**: a running program's process ID.
- **Stack trace**: the error report listing where an exception happened and how it got there.
- **Breakpoint**: a line where a debugger pauses the program.
- **journalctl**: the command that reads systemd's logs.

## Going further

- MIT, *The Missing Semester of Your CS Education*: lecture 3, "Editors (Vim)"; lecture 5, "Command-line Environment" (job control, tmux, dotfiles, SSH); and lecture 7, "Debugging and Profiling".
- `vimtutor`, and Vim's `:help motion.txt` and `:help text-objects`.
- `man tmux`, `man ssh_config` and `man journalctl` for every option.
- Your IDE's debugger guide (IntelliJ IDEA's "Debug code" or VS Code's "Debugging").
