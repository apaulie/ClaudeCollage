## Claims about every number

Many claims in computer science are about *every* natural number: every input size, every loop pass, every depth of recursion. You can't check infinitely many cases. This lesson gives you two tools built for claims of the form "for every $n \geq 0$, $P(n)$": the **well ordering principle** and **mathematical induction**. They turn out to be two views of the same idea.

Throughout, $\mathbb{N}$ means the **natural numbers** $0, 1, 2, 3, \dots$.

## The well ordering principle

Here's a fact that sounds almost too obvious to say:

**Well ordering principle.** Every nonempty set of natural numbers has a smallest element.

The set $\{7, 3, 12\}$ has smallest element 3. Even an infinite set like "all primes" has a smallest element, 2. Why say something so obvious? Because it fails for other sets of numbers, and that's where its power comes from.

- The integers $\{\dots, -2, -1, 0, 1, \dots\}$ have no smallest element. You can always go lower.
- The positive real numbers have no smallest element either. For any $x > 0$, the number $x / 2$ is smaller and still positive.

Analogy: the natural numbers are a staircase to a basement floor. Keep stepping down and you hit the bottom. The positive reals are a ramp that gets closer to the floor without ever reaching it.

You've used this already. Lesson 3's $\sqrt{2}$ proof said "write the fraction in lowest terms." That works because the possible denominators form a nonempty set of natural numbers, so there's a smallest one, and a fraction with the smallest possible denominator can't have a common factor left to cancel.

## Proofs with the well ordering principle

The well ordering principle gives a proof pattern that's a lot like proof by contradiction. It's sometimes called **proof by smallest counterexample**.

To prove "$P(n)$ holds for every $n \in \mathbb{N}$":

1. Suppose not. Then the set of **counterexamples**, the $n$ where $P(n)$ is false, is nonempty.
2. By well ordering, there's a *smallest* counterexample. Call it $m$.
3. Use the fact that $m$ is the smallest, so $P$ holds for everything below $m$, to reach a contradiction. Usually you either show $P(m)$ is actually true, or you find an even smaller counterexample.

### Worked example: every number has a prime factorization

**Claim.** Every integer $n \geq 2$ can be written as a product of one or more primes.

(For example $12 = 2 \cdot 2 \cdot 3$, and a prime like 7 counts as a product of one prime.)

**Proof.** Suppose, for contradiction, that some integers $n \geq 2$ can't be written as a product of primes. By the well ordering principle, there's a smallest such integer. Call it $m$.

$m$ can't be prime, because a prime is a product of one prime. So $m$ is composite: $m = a \cdot b$ for integers $a$ and $b$ with $2 \leq a, b < m$.

Since $a$ and $b$ are both smaller than $m$, and $m$ was the *smallest* number that can't be factored, both $a$ and $b$ *can* be written as products of primes. Put the two products side by side and you have $m$ as a product of primes.

That contradicts how we chose $m$, so there are no counterexamples. $\blacksquare$

The key move is step 3: "everything smaller than $m$ works." That's exactly the idea behind induction.

> **Try it:** With 3-cent and 5-cent stamps, you can make any postage of 8 cents or more. Prove it by smallest counterexample: every $n \geq 8$ equals $3a + 5b$ for some natural numbers $a$ and $b$. (Hint: check 8, 9 and 10 by hand. If the smallest counterexample $m$ were 11 or more, then $m - 3$ is at least 8 and smaller than $m$, so it isn't a counterexample. What does that tell you about $m$?)

## Ordinary induction

Induction is the most important proof method in computer science. To prove $P(n)$ for every natural number $n$. Prove two things:

1. **Base case:** $P(0)$ is true.
2. **Inductive step:** for every $n \geq 0$, if $P(n)$ is true, then $P(n + 1)$ is true.

Then $P(n)$ holds for every natural number $n$. That's the **principle of induction**. Inside the step, the assumption "$P(n)$ is true" is the **inductive hypothesis**. You don't know it's true yet; you're proving an implication.

### The domino analogy

Picture an infinite row of dominoes, numbered $0, 1, 2, \dots$ The base case says domino 0 falls. The inductive step says whenever a domino falls, the next one falls too. Together: domino 0 knocks over 1, which knocks over 2, and so on forever.

Both parts matter. With only the inductive step, nothing ever starts falling. With only the base case, the first domino falls and the rest just stand there.

### Why it's valid

Induction follows from well ordering. If the base case and step hold but some $P(n)$ fails, take the smallest failure $n$. It isn't 0 (base case), so $P(n - 1)$ holds, and the step gives $P(n)$. Contradiction. The two tools are equivalent; induction is usually easier to write.

### The template

Use the same skeleton every time. It keeps you honest.

1. State what you're proving and name the predicate: "Let $P(n)$ be the statement ..."
2. **Base case.** Show $P(0)$ (or wherever you start).
3. **Inductive step.** "Assume $P(n)$ for some $n \geq 0$. We show $P(n + 1)$." Then do it, and point out where you use the inductive hypothesis.
4. **Conclusion.** "By induction, $P(n)$ holds for all $n \geq 0$."

## Worked example 1: adding up $1$ to $n$

**Claim.** For every $n \geq 0$,

$$0 + 1 + 2 + \cdots + n = \frac{n(n + 1)}{2}.$$

> **Try it:** Before proving it, check the formula for $n$ up to 1,000 in Java. This isn't a proof, but it catches a wrong formula before you spend time on one.
>
> ```java
> public class SumCheck {
>
>     public static void main(String[] args) {
>         long runningSum = 0;
>
>         for (long n = 0; n <= 1000; n++) {
>             runningSum = runningSum + n;
>             long formula = n * (n + 1) / 2;
>
>             if (runningSum != formula) {
>                 System.out.println("Mismatch at n = " + n);
>             }
>         }
>
>         System.out.println("Done checking.");
>     }
> }
> ```

**Proof.** Let $P(n)$ be the statement $0 + 1 + \cdots + n = \frac{n(n+1)}{2}$.

*Base case.* $P(0)$: both sides are $0$.

*Inductive step.* Assume $P(n)$ for some $n \geq 0$, that is,

$$0 + 1 + \cdots + n = \frac{n(n + 1)}{2}.$$

We want to show $P(n + 1)$:

$$0 + 1 + \cdots + n + (n + 1) = \frac{(n + 1)(n + 2)}{2}.$$

The first part of the left side is exactly what the hypothesis talks about, so replace it:

$$\underbrace{0 + 1 + \cdots + n}_{\text{inductive hypothesis}} + (n + 1) = \frac{n(n + 1)}{2} + (n + 1).$$

Now it's algebra:

$$\frac{n(n + 1)}{2} + \frac{2(n + 1)}{2} = \frac{(n + 1)(n + 2)}{2}.$$

That's the right side of $P(n + 1)$.

*Conclusion.* By induction, $P(n)$ holds for every $n \geq 0$. $\blacksquare$

The pattern to notice: in the inductive step, find the copy of $P(n)$ hiding inside $P(n + 1)$, swap it out using the hypothesis, and tidy up what's left.

## Worked example 2: a geometric sum

A **geometric sum** adds powers of the same number. A full binary tree of depth $n$ has $1 + 2 + 4 + \cdots + 2^n$ nodes, for example.

**Claim.** For any real number $r \neq 1$ and every $n \geq 0$,

$$1 + r + r^2 + \cdots + r^n = \frac{r^{n+1} - 1}{r - 1}.$$

**Proof.** Let $P(n)$ be that equation.

*Base case.* $P(0)$: the left side is $r^0 = 1$. The right side is $\frac{r - 1}{r - 1} = 1$ (since $r \neq 1$, we aren't dividing by zero).

*Inductive step.* Assume $P(n)$. Then

$$1 + r + \cdots + r^n + r^{n+1} = \frac{r^{n+1} - 1}{r - 1} + r^{n+1}$$

by the inductive hypothesis. Put everything over $r - 1$:

$$= \frac{r^{n+1} - 1 + r^{n+1}(r - 1)}{r - 1} = \frac{r^{n+1} - 1 + r^{n+2} - r^{n+1}}{r - 1} = \frac{r^{n+2} - 1}{r - 1}.$$

That's $P(n + 1)$. By induction, $P(n)$ holds for every $n \geq 0$. $\blacksquare$

With $r = 2$ this says $1 + 2 + 4 + \cdots + 2^n = 2^{n+1} - 1$. That's why the largest value an unsigned 8-bit byte can hold, all eight bits set, is $2^8 - 1 = 255$.

> **Try it:** Prove $1 + 3 + 5 + \cdots + (2n - 1) = n^2$ for every $n \geq 1$ by induction. Your base case is $n = 1$. Induction can start at any number; the claim is then proved from there up.

## Worked example 3: a divisibility claim

**Claim.** For every $n \geq 0$, $n^3 - n$ is divisible by 3.

"Divisible by 3" means equal to $3k$ for some integer $k$.

**Proof.** Let $P(n)$ be "$3$ divides $n^3 - n$."

*Base case.* $P(0)$: $0^3 - 0 = 0 = 3 \cdot 0$. Divisible by 3.

*Inductive step.* Assume $P(n)$: $n^3 - n = 3k$ for some integer $k$. Look at $n + 1$:

$$(n + 1)^3 - (n + 1) = n^3 + 3n^2 + 3n + 1 - n - 1 = (n^3 - n) + 3n^2 + 3n.$$

The first part is $3k$ by the inductive hypothesis, so

$$(n + 1)^3 - (n + 1) = 3k + 3n^2 + 3n = 3(k + n^2 + n),$$

which is divisible by 3. That's $P(n + 1)$. By induction, $P(n)$ holds for all $n \geq 0$. $\blacksquare$

> **Try it:** Prove by induction that $2^n \geq n + 1$ for every $n \geq 0$. You'll need inequalities: from $2^n \geq n + 1$, show $2^{n+1} = 2 \cdot 2^n \geq 2(n + 1) \geq n + 2$. Say why the last $\geq$ holds.

## A bogus induction proof

A small slip in induction can "prove" something absurd. Here's a famous example.

**Bogus claim.** In any group of horses, all the horses are the same color.

**Bogus proof.** Let $P(n)$ be "in any group of $n$ horses, all are the same color." We use induction starting at $n = 1$.

*Base case.* $P(1)$: a group of one horse is all one color. True.

*Inductive step.* Assume $P(n)$. Take any group of $n + 1$ horses and line them up: $h_1, h_2, \dots, h_{n+1}$.

- The first $n$ horses, $h_1, \dots, h_n$, form a group of $n$, so by the hypothesis they're all the same color.
- The last $n$ horses, $h_2, \dots, h_{n+1}$, also form a group of $n$, so they're all the same color.
- The two groups overlap, so all $n + 1$ horses share that color.

So $P(n + 1)$ holds, and by "induction" all horses are the same color.

### Where it breaks

The base case is fine. But the inductive step has to work for **every** $n \geq 1$, and it fails at $n = 1$. With $n + 1 = 2$ horses, the "first $n$" group is $\{h_1\}$ and the "last $n$" group is $\{h_2\}$. They **don't overlap**, so "they share a color" doesn't follow. The domino chain breaks between domino 1 and domino 2.

The lesson: **check the inductive step at the smallest $n$ it has to cover.** That's where hidden assumptions ("there's a horse in the middle") break. Small cases are to induction proofs what edge cases are to code.

> **Try it:** Find the bug in this one. "Claim: for every $n \geq 0$, $n = n + 1$. Inductive step: assume $n = n + 1$. Add 1 to both sides: $n + 1 = n + 2$. That's $P(n+1)$." (The inductive step is actually valid. What's missing?)

## Induction, loops and recursion

Induction is the reasoning behind why loops and recursive code work.

### Recursion

In a recursive method, the base case matches the proof's base case, and the recursive call matches the inductive hypothesis.

```java
/** Returns 0 + 1 + ... + n, for n >= 0. */
static long sumUpTo(long n) {
    if (n == 0) {
        return 0;
    }

    long sumOfSmaller = sumUpTo(n - 1);
    return sumOfSmaller + n;
}
```

To prove `sumUpTo(n)` returns $\frac{n(n+1)}{2}$, use induction on $n$:

- **Base case:** `sumUpTo(0)` returns 0, which is $\frac{0 \cdot 1}{2}$.
- **Inductive step:** assume `sumUpTo(n - 1)` returns the right value for $n - 1$. Then `sumUpTo(n)` returns that plus $n$, which by the algebra in worked example 1 is $\frac{n(n+1)}{2}$.

Writing recursion is already inductive thinking: trust the smaller call and build on it. A missing base case in code is a missing base case in a proof, and you get a `StackOverflowError`.

### Loops and invariants

For loops, the inductive claim is a **loop invariant**: a statement that's true before the loop starts and stays true after every pass. In the `SumCheck` loop above, the invariant is "after the pass for $n$, `runningSum` equals $0 + 1 + \cdots + n$." It holds at the start (the sum is 0), and each pass adds the next number, so it keeps holding: a base case and an inductive step.

> **Try it:** Write a recursive Java method `powerOfTwo(int n)` that returns $2^n$ using `2 * powerOfTwo(n - 1)`. Then write out, in two short paragraphs, the base case and inductive step of a proof that it returns $2^n$ for every $n \geq 0$.

## Key terms

- **Natural numbers** ($\mathbb{N}$): $0, 1, 2, 3, \dots$
- **Well ordering principle**: every nonempty set of natural numbers has a smallest element.
- **Proof by smallest counterexample**: assume there's a counterexample, take the smallest, and reach a contradiction.
- **Induction**: prove $P(0)$ and "$P(n) \implies P(n+1)$" to conclude $P(n)$ for all $n$.
- **Base case**: the first value the claim is proved for directly.
- **Inductive step**: the proof that $P(n)$ implies $P(n + 1)$ for every $n$ from the base up.
- **Inductive hypothesis**: the assumption $P(n)$ made inside the inductive step.
- **Geometric sum**: $1 + r + \cdots + r^n = \frac{r^{n+1} - 1}{r - 1}$ for $r \neq 1$.
- **Loop invariant**: a claim that holds before a loop and after every pass, proved like induction.

## Going further

This lesson follows MIT's *Mathematics for Computer Science* (Lehman, Leighton and Meyer), Chapter 2, "The Well Ordering Principle" (the principle, its proof template, and factoring into primes), and Chapter 5, "Induction," section 5.1 (ordinary induction, its template, worked sums, and a bogus induction proof). Loop invariants come back in Chapter 6, "State Machines," which the next lesson covers. On MIT OpenCourseWare, 6.042J / 6.1200J's lectures on well ordering and on induction cover the same ground.
