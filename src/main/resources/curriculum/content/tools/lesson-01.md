## Why this matters

A graphical program is a set of buttons someone else chose for you. The command line is the parts those buttons are built from. With it you can do things no one made a button for: rename 400 files at once, find the one log line that explains a crash, or fix a server with no screen. Your Debian server, reached over SSH, is all text, so this is its native language.

## Terminal and shell: two different things

People say "terminal" and "shell" as if they were the same, but they are two pieces.

The window you type into is the **terminal** (strictly, a **terminal emulator**, since real terminals were separate machines wired to a big computer). On Omarchy that is probably Alacritty or a similar app. Its only job is to show text and send your keystrokes on.

The program inside that window, the one that reads what you type and runs it, is the **shell**. The most common one is **Bash**. Others include Zsh and Fish. They all work in a similar way.

From your day job: the terminal is the HMI panel, the shell is the controller behind it.

> **Try it:** Run `echo $SHELL` to see which shell you log in with, and `ps -p $$` to see which shell is running right now. They are usually the same.

## The prompt

When the shell is ready for a command, it prints a **prompt**. A typical one looks like this:

```
apaulie@lab:~$
```

Read it left to right: your user name (`apaulie`), the machine's name (`lab`), the folder you are in (`~`, which means your home folder), and `$`, which means you are an ordinary user. If you see `#` instead of `$`, you are running as **root**, the all-powerful admin account. Slow down when you see `#`.

In this app's examples the prompt is left out. You type only the command.

## Commands, arguments and flags

A command line is a program name followed by words. The shell splits what you type at spaces. The first word is the program. The rest are **arguments**, handed to that program.

```bash
ls -l /etc
```

Here `ls` is the program (list files). `-l` is a **flag** (also called an **option**): an argument that changes how the program behaves, here "long format". `/etc` is the folder to list.

Short flags use one dash and one letter, and they can usually be bundled: `ls -l -a` is the same as `ls -la`. Long flags use two dashes and a word: `ls --all`.

How do you learn a program's flags? Two ways:

- `ls --help` prints a short summary. Almost every program supports it.
- `man ls` opens the **manual page**, the full reference. Move with the arrow keys, search with `/word`, and quit with `q`.

> **Try it:** Run `man ls` and search for "human" by typing `/human` and pressing Enter. Find the flag that prints sizes like `4.0K` instead of `4096`. Quit with `q`, then try `ls -lh`.

## The filesystem is a tree

On Linux, every file lives in one big tree. The top of the tree is called the **root directory** and is written as a single slash, `/`. ("Directory" is the proper word for a folder.)

Some branches you'll meet often:

| Path | What lives there |
|---|---|
| `/home/apaulie` | Your own files |
| `/etc` | System settings files |
| `/var/log` | Log files |
| `/usr/bin` | Most installed programs |
| `/tmp` | Scratch space, cleared on reboot |

Think of the tree like a building's wiring diagram: one main panel at the top (`/`), sub-panels below it, and circuits below those. A **path** is the route from a panel to the thing you want, with each step separated by `/`.

## Absolute and relative paths

There are two ways to give a path.

An **absolute path** starts at the root, so it begins with `/`. It means the same thing no matter where you are: `/home/apaulie/notes/todo.txt`.

A **relative path** starts from where you are now, your **working directory**. It does not begin with `/`. If you are in `/home/apaulie`, then `notes/todo.txt` points to the same file as the absolute path above.

A few shortcuts are part of every path:

- `.` means "this directory".
- `..` means "the directory above this one" (the **parent**).
- `~` means your home directory. The shell replaces it with `/home/apaulie` before running the command.

So if you are in `/home/apaulie/notes`, then `../projects` means `/home/apaulie/projects`, and `./todo.txt` is just `todo.txt` said out loud.

> **Try it:** Run `pwd` (print working directory). Then `cd /var/log`, `pwd`, `cd ..`, `pwd`, `cd ~`, `pwd`. Watch how each relative move is measured from where you were.

## Moving around and looking

These three you'll use hundreds of times a day:

- `pwd` prints where you are.
- `cd PATH` changes where you are. `cd` with nothing after it takes you home. `cd -` jumps back to the last place you were.
- `ls` lists what's here. `ls -l` shows details. `ls -a` also shows **hidden files**, whose names start with a dot, such as `.bashrc`.

Press **Tab** while typing a path and the shell fills in the rest. Press it twice to see all matches.

## Making, copying, moving and deleting

```bash
mkdir projects
mkdir -p projects/shell-practice/logs
```

`mkdir` makes a directory. `-p` makes any missing parents along the way, and doesn't complain if the directory already exists.

```bash
cp notes.txt notes-backup.txt
cp -r projects projects-backup
```

`cp` copies. To copy a whole directory you need `-r` (**recursive**: go into every subfolder).

```bash
mv draft.txt final.txt
mv final.txt ~/projects/
```

`mv` moves. There is no separate "rename" command: renaming is just moving a file to a new name in the same place.

```bash
rm old-notes.txt
rm -r old-project
rmdir empty-folder
```

`rm` removes. Here's the part that bites beginners: **there is no trash can**. A file removed with `rm` is gone. `rm -r` removes a directory and everything under it. Add `-i` to be asked before each file while you're learning: `rm -ri old-project`.

Before any `rm -r`, run `ls` on the same path first, to see what you're about to delete.

> **Try it:** In your home folder run `mkdir -p sandbox/a/b`, then `touch sandbox/a/b/file.txt` (touch makes an empty file). Copy `sandbox` to `sandbox2` with `cp -r`, rename `sandbox2` to `sandbox-copy` with `mv`, and list both with `ls -R`. Remove `sandbox-copy` with `rm -ri` and answer the questions.

## Permissions: who may do what

Run `ls -l` and you'll see lines like this:

```
-rwxr-xr-- 1 apaulie apaulie 1204 Dec 28 09:15 backup.sh
```

The first block, `-rwxr-xr--`, is the **permission string**. Split it like this:

| Part | Meaning |
|---|---|
| `-` | file type: `-` file, `d` directory, `l` link |
| `rwx` | what the **owner** (`apaulie`) may do |
| `r-x` | what the **group** may do |
| `r--` | what **everyone else** may do |

The three letters are **r**ead, **w**rite and e**x**ecute (run it as a program). A dash means "not allowed". For a directory, `x` means "may enter it".

Think of it like keys on a job site: the owner has a full set, the crew (group) has some, and visitors (others) can only look through the window.

You change permissions with `chmod` (change mode). The readable form uses letters:

```bash
chmod u+x backup.sh
chmod go-w notes.txt
```

`u` is the owner (user), `g` the group, `o` others, `a` all. `+` adds a permission and `-` takes one away. The first line lets you run your script. The second stops group and others from writing to your notes.

You'll also see a number form, like `chmod 755 backup.sh`. Each digit is one of the three groups, made by adding read = 4, write = 2, execute = 1. So 7 is `rwx`, 5 is `r-x` and 4 is `r--`. That means `755` is `rwxr-xr-x` and `644` is `rw-r--r--`, the usual setting for an ordinary file.

> **Try it:** Make a file with `echo 'echo hello from a script' > hello.sh`. Try `./hello.sh`. You'll get "Permission denied". Run `chmod u+x hello.sh`, check `ls -l hello.sh`, and run `./hello.sh` again.

## Three streams: input, output and errors

Every program starts with three open channels, called **streams**:

- **Standard input** (stdin, number 0): where it reads from. By default, your keyboard.
- **Standard output** (stdout, number 1): where normal results go. By default, the screen.
- **Standard error** (stderr, number 2): where error messages go. Also the screen by default.

Two output streams let you send results one place and still see the errors.

## Redirection: pointing streams at files

**Redirection** sends a stream to a file, or reads a stream from one.

```bash
ls -l /etc > etc-listing.txt
```

`>` sends standard output into a file. If the file exists, it is **overwritten** without warning.

```bash
date >> run-history.txt
```

`>>` **appends** to the end of the file instead. Use it for logs and history.

```bash
sort < names.txt
```

`<` feeds a file into standard input.

Errors need their stream number:

```bash
ls /does-not-exist 2> errors.txt
ls /etc /does-not-exist > results.txt 2>&1
```

`2>` redirects standard error. `2>&1` means "send stream 2 wherever stream 1 is going right now", so the second line puts both results and errors into `results.txt`. Order matters: the `> results.txt` has to come first.

A common beginner slip is `sort names.txt > names.txt`. The shell empties `names.txt` for the output *before* `sort` gets to read it, and you end up with an empty file. Write to a new name, then move it.

> **Try it:** Run `ls ~ /nope`. You see one listing and one error. Now run `ls ~ /nope > out.txt` and notice the error still shows on screen, because only stdout went to the file. Run `cat out.txt` to check. Then try `ls ~ /nope > out.txt 2>&1` and look again.

## Pipes: chaining programs together

A **pipe**, written `|`, connects one program's standard output straight into the next program's standard input. No file in between.

```bash
ls -l /usr/bin | wc -l
```

`ls` lists the programs, and `wc -l` counts the lines it receives. The answer is roughly how many programs you have installed.

Think plumbing: each program is a fitting, and the pipe joins them so the flow passes through each in order. Small tools, joined, do big jobs.

```bash
history | grep ssh | tail -5
```

That reads: take my command history, keep only lines that mention ssh, show the last five. You'll do a lot more of this in the next lesson.

Pipes carry only standard output. Errors still go to the screen unless you redirect them too.

## Environment variables and PATH

The shell keeps a set of named values that programs can read. These are **environment variables**. By habit their names are in capitals.

```bash
echo $HOME
echo $USER
env | sort
```

The `$` tells the shell "replace this with the variable's value". `env` prints all of them.

You can set one for your current shell like this (no spaces around `=`):

```bash
export EDITOR=nvim
```

`export` makes it visible to programs you start from this shell. It lasts until you close the terminal. To keep it, you put the line in a startup file such as `~/.bashrc`, which you'll see in lesson 3.

The most important variable is **PATH**. When you type `ls`, how does the shell find the program? It looks through a list of directories, in order, and runs the first `ls` it finds. That list is `PATH`, with directories separated by colons:

```bash
echo $PATH
```

You might see `/usr/local/bin:/usr/bin:/bin`. The command `which ls` (or `type ls`) tells you which file actually runs.

This explains why `./hello.sh` needs the `./`. Your current directory is not in `PATH` (on purpose, for safety), so you have to give the path yourself.

> **Try it:** Run `which ls python3 git`. Then run `echo $PATH | tr ':' '\n'` to see each PATH directory on its own line. `tr` swaps characters: here, colons for line breaks.

## sudo: borrowing admin rights, carefully

Some jobs need root: installing packages, editing files in `/etc`, restarting system services. Rather than logging in as root, you prefix one command with **sudo** ("superuser do"):

```bash
sudo apt update
```

On Omarchy, which is Arch-based, the package tool is `pacman` instead: `sudo pacman -Syu`.

sudo asks for your own password and runs that one command as root. It's like a supervisor's key that you sign out for one task and hand back.

A few habits keep you safe:

- Don't put `sudo` in front of a command just because it failed. Read the error first. "Permission denied" on a file in your home folder usually means something else is wrong.
- Never paste a `sudo` command from the web until you understand every word.
- Be extra careful with `sudo rm`. Root can delete files that would break the system, and nothing stops it.
- `sudo` only applies to the command itself. In `sudo echo hi > /etc/file`, the redirection is done by your own shell, not by root, so it still fails. You'd use `echo hi | sudo tee /etc/file` instead.

## Key terms

- **Terminal (emulator)**: the window that shows text and passes on your keystrokes.
- **Shell**: the program that reads your commands and runs them, such as Bash.
- **Prompt**: the text the shell prints when it's ready for a command.
- **Argument / flag**: words after a command; flags change how it behaves.
- **Root directory (`/`)**: the top of the filesystem tree.
- **Absolute path**: a path from `/`; means the same thing anywhere.
- **Relative path**: a path from your current working directory.
- **`.`, `..`, `~`**: this directory, the parent directory, your home directory.
- **Permissions (rwx)**: read, write and execute rights for owner, group and others.
- **chmod**: changes a file's permissions.
- **stdin, stdout, stderr**: a program's input, normal output and error output (0, 1, 2).
- **Redirection (`>`, `>>`, `<`, `2>`)**: sending a stream to or from a file.
- **Pipe (`|`)**: feeding one program's output into the next program's input.
- **Environment variable**: a named value the shell passes to programs.
- **PATH**: the list of directories the shell searches for programs.
- **sudo**: runs one command as root.

## Going further

- MIT, *The Missing Semester of Your CS Education*, lecture 1, "Course overview + the shell", covers this same ground with a live demo. Watch it after this reading for a second explanation.
- The **Bash Reference Manual** (GNU), sections on "Redirections" and "Shell Parameters", is the precise reference when you want the exact rules.
- `man bash`, `man chmod` and `man hier` (a tour of the standard directory layout) are already on your machines.
