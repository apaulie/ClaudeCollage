## Why Git is worth understanding properly

Most people learn Git as a handful of spells: `add`, `commit`, `push`, and panic when something goes wrong. The commands make much more sense once you know the small model underneath. With the model in your head, a confusing message turns into a question you can answer.

**Git** is a **version control system**: it records the history of a folder of files so you can see what changed, go back, and work on several ideas at once. **GitHub** is a website that hosts Git repositories and adds tools for working with other people. They're different things: Git runs on your machine and works fine with no internet.

## The model: snapshots in a graph

Each time you save your work in Git, it records a **commit**: a full snapshot of every tracked file at that moment, plus who made it, when, a message, and a pointer to the commit before it (its **parent**).

Because each commit points back to its parent, the history forms a chain. When work splits and later rejoins, the chain becomes a **graph**:

```
A <- B <- C <- F        main
           \
            D <- E      add-quiz
```

Each letter is a commit. Commits never change once made, and each one has an ID, a long **hash** like `3f9a1c2...`, usually shortened to the first seven characters.

The analogy: commits are like revision-stamped drawings. Rev C doesn't overwrite rev B; both stay in the drawer, and C notes that it came from B. You can always pull out an old revision.

## Three places your changes live

This is the part that confuses most beginners. A change can sit in three places:

1. The **working tree**: the actual files in your folder, as you edit them.
2. The **staging area** (also called the **index**): the changes you've picked to go into the next commit.
3. The **repository**: the commits themselves, stored in the hidden `.git` folder.

Why a staging area? So one commit can hold one logical change. If you fixed a bug and also renamed a variable somewhere else, you can stage and commit them separately.

Think of packing a shipment. The workbench is your working tree. The box is the staging area: you choose what goes in. Sealing and labeling the box is the commit.

## The everyday commands

```bash
mkdir git-practice
cd git-practice
git init
```

`git init` creates an empty repository (the `.git` folder) here.

The first time on a machine, tell Git who you are, since every commit records it:

```bash
git config --global user.name "Your Name"
git config --global user.email "you@example.com"
```

Then the loop you'll repeat all day:

```bash
echo "# Practice" > README.md
git status
git add README.md
git status
git commit -m "Add README"
git log --oneline
```

- `git status` tells you what's changed, what's staged and what isn't. Run it constantly. It's free and it often tells you the next command to type.
- `git add FILE` stages a file's current content.
- `git commit -m "message"` makes a commit from what's staged.
- `git log --oneline` lists commits, newest first. Add `--graph --all` to see branches drawn out.

To see changes before committing:

- `git diff` shows changes in the working tree that are *not* staged yet.
- `git diff --staged` shows what *is* staged, which is what the next commit will contain.

A good commit message says what the change does, in the imperative: "Add quiz validation", not "stuff" or "fixed it". Your future self is the main reader.

> **Try it:** Make the `git-practice` repo above. Add a second line to `README.md`, then run `git diff`, `git add README.md`, `git diff` (now empty) and `git diff --staged` (now shows your change). Commit it and check `git log --oneline`.

## Branches and HEAD

A **branch** is just a movable name that points at a commit. That's all it is: a label, not a copy of your files. When you commit on a branch, the label moves forward to the new commit.

**HEAD** is Git's name for "where you are now". Usually it points at a branch, which points at a commit.

```bash
git switch -c add-quiz
```

This creates a branch called `add-quiz` at the current commit and moves HEAD onto it. (`git checkout -b add-quiz` is the older way to say the same thing.) Commits you make now move `add-quiz` forward and leave `main` where it was.

```bash
git switch main
```

This moves HEAD back to `main` and changes your working tree to match it. Git will stop you if you have uncommitted changes that would be overwritten, so commit or stash them first.

A branch is like a sticky tab on a page in the revision drawer. Moving a tab is cheap, and making one costs nothing, so make branches freely: one per feature or fix.

> **Try it:** In `git-practice`, run `git switch -c notes`, add a file `notes.txt`, and commit it. Run `git log --oneline --graph --all`. Switch back to `main` and run `ls`: `notes.txt` is gone from the folder, because `main` doesn't have it. Switch to `notes` again and it's back.

## Merging and conflicts

To bring a branch's work into `main`, switch to `main` and merge:

```bash
git switch main
git merge add-quiz
```

If `main` hasn't moved since you branched, Git just slides the `main` label forward. That's a **fast-forward**. If both branches have new commits, Git makes a **merge commit** with two parents, joining the two lines of history.

Usually Git combines changes by itself. If both branches changed the *same lines* of the same file, it can't know which you want, and you get a **merge conflict**. Git marks the spot in the file:

```
<<<<<<< HEAD
int passPercent = 80;
=======
int passPercent = 75;
>>>>>>> add-quiz
```

The part above `=======` is what your current branch has; the part below is what the incoming branch has. To resolve it:

1. Edit the file to what it should be, and delete the three marker lines.
2. `git add` the file to mark it resolved.
3. `git commit` to finish the merge.

`git status` lists the files still in conflict. If you want to give up and go back to before the merge, `git merge --abort`.

A conflict isn't an error or a broken repo. It's Git asking you a question it can't answer alone.

> **Try it:** On `main`, change line 1 of `README.md` and commit. Switch to `notes`, change the same line differently, and commit. Switch to `main` and `git merge notes`. Open the file, resolve the conflict by hand, then `git add README.md` and `git commit`.

## Remotes: clone, fetch, pull and push

A **remote** is another copy of the repository, usually on GitHub, that you sync with. The default name for it is `origin`.

```bash
git clone git@github.com:apaulie/ClaudeCollage.git
```

`git clone` copies a whole repository, history and all, and sets `origin` to where it came from.

Then four verbs move commits back and forth:

- `git fetch` downloads new commits from the remote but doesn't change your files. Your view of the remote's branches (like `origin/main`) updates.
- `git pull` is a fetch followed by a merge into your current branch.
- `git push` uploads your branch's new commits to the remote.
- `git push -u origin add-quiz` pushes a new branch and remembers the link, so later a plain `git push` is enough.

If someone else pushed first, your push is refused with a message about the remote containing work you don't have. That's Git protecting their commits. `git pull`, resolve anything that comes up, then push again.

The URL above uses SSH, so it uses the same key setup you learned in lesson 3, with your public key added to your GitHub account.

## GitHub: repos, pull requests and READMEs

On GitHub, each project is a **repository** (repo), public or private. Beyond hosting, GitHub adds:

- A **pull request** (PR): a request to merge one branch into another, with a page showing the diff, a place for comments, and the results of automatic checks such as tests. Even working alone, PRs are a good habit: push a branch, open a PR, read your own diff on the page, then merge.
- **Issues** for tracking bugs and to-dos.
- **Actions** for running tests or builds automatically on every push.

The usual flow is: branch, commit, push the branch, open a PR, review, merge on GitHub, then `git switch main` and `git pull` locally.

The **README** (`README.md`) is the front page of a repo. GitHub shows it below the file list. For a portfolio, it's often the only thing a hiring manager reads. A good README holds:

- **What it is**, in one or two sentences, and who it's for.
- **A screenshot or example output**, if there's anything to see.
- **How to run it**: what to install and the exact commands.
- **How it's built**: the main tech and a short note on the design.
- **Status**: finished, in progress, or a learning project, and what you'd do next.

Write it for a stranger who has two minutes. Clear and short beats long.

## .gitignore and secrets

Some files should never be committed: build output (`target/`), editor settings, logs, and above all **secrets**. A `.gitignore` file lists patterns Git should leave alone:

```
target/
*.log
.env
.idea/
```

Commit the `.gitignore` itself so the rule applies for everyone.

**Never commit secrets**: passwords, API keys, private keys, `.env` files with real values. Here's why it's worse than it looks: deleting the file in a later commit doesn't remove it from history. Every old commit still holds it, and anyone who can clone the repo can read it. If a secret is ever committed, treat it as leaked: change (rotate) the secret right away, then clean up.

The safe pattern is to commit a `.env.example` with fake placeholder values, and keep the real `.env` out with `.gitignore`.

> **Try it:** In `git-practice`, create `.env` containing `API_KEY=not-a-real-key`. Run `git status`: Git offers to track it. Add a `.gitignore` with the line `.env`, run `git status` again, and see that `.env` is no longer listed. Commit the `.gitignore`.

## Undoing things safely

Each kind of undo matches one of the three places from earlier.

**Throw away edits in the working tree** (not yet staged):

```bash
git restore README.md
```

This puts the file back to how it was at the last commit. The edits are gone for good, so be sure.

**Unstage a file** but keep your edits:

```bash
git restore --staged README.md
```

**Undo a commit that's already pushed or shared**: use `revert`.

```bash
git revert 3f9a1c2
```

`git revert` makes a *new* commit that does the opposite of the old one. History stays intact, so it's safe on shared branches. It's like issuing a new drawing revision that says "back to how rev B was", rather than pulling rev C out of everyone's drawer.

**Move a branch back** (only for commits you haven't pushed): use `reset`.

```bash
git reset --soft HEAD~1
git reset --hard HEAD~1
```

`HEAD~1` means "one commit before HEAD". `--soft` moves the branch back but keeps the changes staged, handy for redoing your last commit. `--hard` moves the branch back *and* wipes the working tree to match, deleting uncommitted work.

The rule of thumb:

| Situation | Use |
|---|---|
| Discard unstaged edits to a file | `git restore FILE` |
| Unstage a file | `git restore --staged FILE` |
| Undo a pushed commit | `git revert HASH` |
| Redo your last, unpushed commit | `git reset --soft HEAD~1` |

Avoid `reset --hard` and `push --force` on anything others have pulled. They rewrite history that someone else may be building on.

And if you think you've lost a commit, `git reflog` lists everywhere HEAD has been recently. Commits are rarely truly gone.

> **Try it:** Make a commit with a silly change. Undo it with `git revert HEAD` and look at `git log --oneline`: there are now two commits. Then make another silly commit and undo it with `git reset --soft HEAD~1`; check `git status` and `git log --oneline` to see the difference.

## Key terms

- **Git**: a version control system that records a project's history.
- **GitHub**: a website that hosts Git repositories and adds pull requests, issues and Actions.
- **Commit**: a snapshot of the project with a message, author and parent.
- **Working tree / staging area / repository**: your files / what's picked for the next commit / the saved commits.
- **Branch**: a movable name pointing at a commit.
- **HEAD**: where you are now, usually a branch.
- **Merge / merge conflict**: joining two branches / both changed the same lines.
- **Remote (`origin`)**: another copy of the repo you sync with.
- **fetch / pull / push**: download commits / download and merge / upload commits.
- **Pull request**: a GitHub page proposing to merge one branch into another.
- **README**: a repo's front page.
- **.gitignore**: patterns of files Git should not track.
- **revert vs reset**: undo with a new commit / move the branch back in history.

## Going further

- MIT, *The Missing Semester of Your CS Education*, lecture 6, "Version Control (Git)", builds Git up from the same snapshot-and-graph model.
- *Pro Git* by Scott Chacon and Ben Straub (free online): chapter 2, "Git Basics", chapter 3, "Git Branching", and chapter 7.7, "Reset Demystified", for the three places in depth.
- GitHub Docs, "About pull requests" and "About READMEs".
- `git help everyday` and `git help revert` for Git's own manual pages.
