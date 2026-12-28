## Building bigger statements from smaller ones

Real claims are usually built from smaller propositions: "the user is logged in **and** the token hasn't expired," or "the port is 22 **or** the port is 2222."

The words that glue propositions together are **logical connectives** (also called **operators**). You already use them every day in Java. This lesson gives them their math names, shows how to work out exactly when a combined statement is true, and then adds the ideas of "for every" and "there exists."

## The six connectives

Here are the connectives you'll see, with their symbols and their Java equivalents for two booleans `p` and `q`.

| Name | Read as | Symbol | Java |
|---|---|---|---|
| NOT | "not $P$" | $\neg P$ (also $\overline{P}$) | `!p` |
| AND | "$P$ and $Q$" | $P \land Q$ | `p && q` |
| OR | "$P$ or $Q$" | $P \lor Q$ | `p \|\| q` |
| XOR | "$P$ or $Q$ but not both" | $P \oplus Q$ | `p ^ q` or `p != q` |
| IMPLIES | "if $P$ then $Q$" | $P \implies Q$ | `!p \|\| q` |
| IFF | "$P$ if and only if $Q$" | $P \iff Q$ | `p == q` |

A few notes:

- **OR in math is inclusive.** $P \lor Q$ is true when either one or both are true. Everyday English often means "one or the other, not both" ("soup or salad"). That exclusive meaning is XOR.
- **IMPLIES has no Java operator**, but `!p || q` behaves exactly like it. You'll see why with truth tables below.
- **XOR** is "they differ." Bitwise `^` is at the heart of many ciphers, because XOR-ing twice with the same key gets you back the original.

## Truth tables

A **truth table** lists every possible combination of truth values for the pieces and shows what the whole statement comes out to. With two pieces there are $2 \times 2 = 4$ rows. With three pieces there are $2^3 = 8$. In general, $n$ pieces give $2^n$ rows.

Here are the basic connectives in one table:

| $P$ | $Q$ | $\neg P$ | $P \land Q$ | $P \lor Q$ | $P \oplus Q$ | $P \implies Q$ | $P \iff Q$ |
|---|---|---|---|---|---|---|---|
| T | T | F | T | T | F | T | T |
| T | F | F | F | T | T | F | F |
| F | T | T | F | T | T | T | F |
| F | F | T | F | F | F | T | T |

To build a truth table for a bigger formula, work from the inside out, adding a column for each piece. Take $(P \lor Q) \land \neg P$:

| $P$ | $Q$ | $P \lor Q$ | $\neg P$ | $(P \lor Q) \land \neg P$ |
|---|---|---|---|---|
| T | T | T | F | F |
| T | F | T | F | F |
| F | T | T | T | T |
| F | F | F | T | F |

Look at the last column: it is true in exactly one row, where $P$ is false and $Q$ is true. So this whole formula means the same thing as $\neg P \land Q$. A truth table let you simplify it.

Analogy: a truth table is an exhaustive unit test. Two boolean inputs have only four combinations, so you can test every one. That's why a truth table *is* a proof for formulas like these: no case 40 can hide.

> **Try it:** Make a truth table for $\neg P \lor Q$ and compare its last column to the column for $P \implies Q$ above. They should match row for row. That's why `!p || q` works as "implies" in code.

## Equivalence

Two formulas are **equivalent** if they have the same truth value in every row of the truth table. We write $A \equiv B$ (some books use $\iff$). You just saw one:

$$P \implies Q \;\equiv\; \neg P \lor Q$$

Equivalent formulas are interchangeable, which is exactly what a refactoring may do with a condition.

### De Morgan's laws

Two equivalences come up so often they have a name, **De Morgan's laws**:

$$\neg (P \land Q) \;\equiv\; \neg P \lor \neg Q$$

$$\neg (P \lor Q) \;\equiv\; \neg P \land \neg Q$$

In words: to negate an AND or an OR, negate each piece and swap AND for OR (or OR for AND).

Everyday version: "It's not true that I have both my keys and my badge" means "I'm missing my keys, or I'm missing my badge (or both)."

Code version, which you've probably written:

```java
// These two conditions are the same.
boolean cannotEnter = !(hasBadge && isOnShift);

boolean cannotEnterRewritten = !hasBadge || !isOnShift;
```

A classic bug is to "negate" `a && b` as `!a && !b`. That's wrong: it's only true when *both* are missing, not when *either* is.

> **Try it:** Prove the first De Morgan law with a truth table. Make columns for $P \land Q$, $\neg(P \land Q)$, $\neg P$, $\neg Q$ and $\neg P \lor \neg Q$, and check that the two you care about match in all four rows.

### The contrapositive

Here's an equivalence that proofs rely on constantly. The **contrapositive** of $P \implies Q$ is $\neg Q \implies \neg P$: flip the sides *and* negate both.

$$P \implies Q \;\equiv\; \neg Q \implies \neg P$$

"If it's raining, the ground is wet" is equivalent to "If the ground is not wet, it's not raining."

Compare the two look-alikes from last lesson:

| Name | Form | Equivalent to $P \implies Q$? |
|---|---|---|
| Converse | $Q \implies P$ | No |
| Inverse | $\neg P \implies \neg Q$ | No |
| Contrapositive | $\neg Q \implies \neg P$ | **Yes** |

The converse and inverse are equivalent to *each other* (each is the other's contrapositive), but not to the original. Next lesson you'll use the contrapositive as a proof method.

> **Try it:** Write the converse, inverse and contrapositive of "If a password is at least 12 characters, then it passes the length check." Which ones must be true if the original is?

## Valid and satisfiable

Some formulas are special.

- A formula is **valid** (also called a **tautology**) if it's true in *every* row. Example: $P \lor \neg P$. Either it's raining or it isn't.
- A formula is **satisfiable** if it's true in *at least one* row. Example: $P \land Q$ (true when both are true).
- A formula that's true in *no* row is **unsatisfiable** (a **contradiction**). Example: $P \land \neg P$.

These connect neatly. $A$ is valid exactly when $\neg A$ is unsatisfiable. And $A \equiv B$ exactly when $A \iff B$ is valid.

Checking satisfiability by brute force means trying all $2^n$ rows: 100 variables means $2^{100}$ rows. Whether there's a fundamentally faster way is the **SAT problem**, one of the central open questions in computer science (you'll meet it as "P vs NP" in the algorithms course). In practice, SAT solvers handle huge formulas well enough to check hardware designs and find software bugs.

## Logic in your code

Every `if` condition is a propositional formula. That means everything above applies directly.

**Simplifying conditions.** Suppose you see this:

```java
if ((isAdmin && isActive) || (isAdmin && !isActive)) {
    showAdminPanel();
}
```

With $A$ for `isAdmin` and $B$ for `isActive`, that's $(A \land B) \lor (A \land \neg B)$. Pull out the $A$ and you get $A \land (B \lor \neg B)$. Since $B \lor \neg B$ is always true, the whole thing is just $A$:

```java
if (isAdmin) {
    showAdminPanel();
}
```

Shorter, and easier to review for a security hole.

**Short-circuiting.** In Java, `&&` and `||` are **short-circuit** operators. `p && q` doesn't evaluate `q` if `p` is already false, because the answer is already known to be false. `p || q` skips `q` if `p` is true.

As logic, $P \land Q$ and $Q \land P$ are equivalent. As code, the order matters when one side has an effect or might crash:

```java
// Safe: if user is null, the second part never runs.
if (user != null && user.isAdmin()) {
    grantAccess();
}

// Crashes with a NullPointerException when user is null.
if (user.isAdmin() && user != null) {
    grantAccess();
}
```

Same logic, different evaluation order. Keep that in mind when you rewrite a condition.

> **Try it:** Simplify `!(!loggedIn || expired)` using De Morgan's laws. (Answer: `loggedIn && !expired`.)

## Predicates: statements with blanks

Recall that "$x + 1 = 4$" isn't a proposition, because its truth depends on $x$. A statement with one or more variables in it is a **predicate**. Plug in values and it becomes a proposition.

Write it like a function: $P(x)$ could mean "$x$ is prime." Then $P(7)$ is true and $P(8)$ is false.

The Java analogy is a `Predicate<Integer>` or any method returning `boolean`. `isPrime(7)` gives a value; `isPrime` alone doesn't.

## Quantifiers: "for all" and "there exists"

To turn a predicate into a proposition without picking a specific value, you **quantify** it. There are two quantifiers.

- **Universal** quantifier $\forall$, read "for all." $\forall x.\, P(x)$ means "$P(x)$ is true for every $x$."
- **Existential** quantifier $\exists$, read "there exists." $\exists x.\, P(x)$ means "$P(x)$ is true for at least one $x$."

You always need to know which values $x$ ranges over. That set is the **domain** (sometimes the "domain of discourse"). "$\forall x.\, x^2 \geq 0$" is true when the domain is the real numbers. "$\exists x.\, x^2 = 2$" is true for the reals but false for the integers. Same formula, different domain, different answer.

In code terms:

- $\forall$ is `allMatch`: a loop that fails as soon as it finds a bad element.
- $\exists$ is `anyMatch`: a loop that succeeds as soon as it finds a good element.

```java
boolean everyPortIsHigh = ports.stream().allMatch(port -> port > 1024);

boolean somePortIsSsh = ports.stream().anyMatch(port -> port == 22);
```

## Negating quantified statements

How do you say "not every port is high"? It means "there is some port that is not high."

$$\neg \forall x.\, P(x) \;\equiv\; \exists x.\, \neg P(x)$$

$$\neg \exists x.\, P(x) \;\equiv\; \forall x.\, \neg P(x)$$

These are De Morgan's laws for quantifiers. To push a NOT through a quantifier, flip $\forall$ to $\exists$ (or the other way) and negate what's inside.

This is what a counterexample *is*: to show "for all $x$, $P(x)$" is false, you show "there exists $x$ with not $P(x)$."

Worked example. Negate "every user has a strong password and two-factor login."

1. Write it as $\forall u.\, (S(u) \land T(u))$.
2. Negate: $\neg \forall u.\, (S(u) \land T(u))$.
3. Push the NOT through the quantifier: $\exists u.\, \neg (S(u) \land T(u))$.
4. De Morgan inside: $\exists u.\, (\neg S(u) \lor \neg T(u))$.

In words: "some user has a weak password or doesn't have two-factor login." That's exactly what an auditor would go looking for.

> **Try it:** Negate each statement, pushing the NOT all the way in.
> 1. "Every server is patched."
> 2. "Some log entry contains an error."
> 3. "For every $x$, if $x > 0$ then $x^2 > 0$." (Hint: the negation of $P \implies Q$ is $P \land \neg Q$.)

## Order of quantifiers matters

When a statement has more than one quantifier, the order changes the meaning. Let the domain be all people and $L(x, y)$ mean "$x$ loves $y$."

- $\forall x.\, \exists y.\, L(x, y)$: "everyone loves someone." Each person can pick a different someone.
- $\exists y.\, \forall x.\, L(x, y)$: "there is someone whom everyone loves." One single person, loved by all.

The second is much stronger: it implies the first, not the other way around.

A number example with the integers as the domain:

- $\forall n.\, \exists m.\, m > n$: "for every integer, there's a bigger one." True: take $m = n + 1$.
- $\exists m.\, \forall n.\, m > n$: "there's an integer bigger than every integer." False: no largest integer exists.

Think of it as a game, read left to right. For each $\forall$, your opponent picks a value. For each $\exists$, you pick a value, and you get to see everything chosen before you. In $\forall n.\, \exists m$, the opponent picks $n$ first, and then you pick $m = n + 1$. You win. In $\exists m.\, \forall n$, you have to commit to $m$ first, and the opponent just picks $n = m$. You lose.

In code, the order of nested loops works the same way:

```java
// "For every request, some server can handle it."
boolean everyRequestHandled = requests.stream()
        .allMatch(request -> servers.stream().anyMatch(server -> server.canHandle(request)));

// "Some single server can handle every request."
boolean oneServerHandlesAll = servers.stream()
        .anyMatch(server -> requests.stream().allMatch(request -> server.canHandle(request)));
```

> **Try it:** With the integers as the domain, decide true or false:
> 1. $\forall x.\, \exists y.\, x + y = 0$
> 2. $\exists y.\, \forall x.\, x + y = 0$
> 3. $\exists x.\, \forall y.\, x \cdot y = 0$
>
> (Answers: 1 true, pick $y = -x$. 2 false. 3 true, pick $x = 0$.)

## Key terms

- **Connective**: a word like AND, OR, NOT that builds bigger propositions from smaller ones.
- **Inclusive OR** ($\lor$): true if at least one side is true; **XOR** ($\oplus$): true if exactly one side is true.
- **Truth table**: a table of every combination of input truth values and the result.
- **Equivalent** ($\equiv$): true in exactly the same rows of the truth table.
- **De Morgan's laws**: $\neg(P \land Q) \equiv \neg P \lor \neg Q$ and $\neg(P \lor Q) \equiv \neg P \land \neg Q$.
- **Contrapositive**: $\neg Q \implies \neg P$, which is equivalent to $P \implies Q$.
- **Valid / tautology**: true in every row. **Satisfiable**: true in at least one row. **Unsatisfiable**: true in none.
- **Short-circuit evaluation**: `&&` and `||` stop as soon as the result is known.
- **Predicate**: a statement with variables, which becomes a proposition when the variables are filled in.
- **Universal quantifier** ($\forall$): "for all." **Existential quantifier** ($\exists$): "there exists."
- **Domain**: the set of values a quantified variable ranges over.

## Going further

This lesson follows MIT's *Mathematics for Computer Science* (Lehman, Leighton and Meyer), Chapter 3, "Logical Formulas": section 3.1 (connectives and truth tables), 3.2 (propositional logic in computer programs), 3.3 and 3.4 (equivalence, validity and the algebra of propositions), 3.5 (the SAT problem) and 3.6 (predicate formulas and quantifiers). On MIT OpenCourseWare, 6.042J / 6.1200J's lectures on propositional logic and on quantifiers and predicate logic cover the same material.
