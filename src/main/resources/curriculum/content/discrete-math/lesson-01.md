## Why bother proving things?

You already know how to convince yourself that code works: you run it on some inputs and check the output. That's testing, and it's useful. But a test only tells you about the inputs you tried.

Here's a famous warning. Take the formula $n^2 + n + 41$ and plug in whole numbers starting at 0:

| $n$ | $n^2 + n + 41$ | prime? |
|---|---|---|
| 0 | 41 | yes |
| 1 | 43 | yes |
| 2 | 47 | yes |
| 3 | 53 | yes |
| 10 | 151 | yes |
| 20 | 461 | yes |

It keeps giving primes. In fact it gives a prime for every $n$ from 0 up to 39. Forty passing tests in a row. It would be easy to declare "this formula always makes primes" and move on.

Then $n = 40$ gives $40^2 + 40 + 41 = 1681 = 41 \cdot 41$. Not prime.

That's why proofs exist. A **proof** is an argument that shows a claim is true for *every* case it covers, not just the ones you checked. In security, this matters: attackers don't use your test inputs. They look for case 40.

> **Try it:** Check the claim yourself with a few lines of Java. Run it and find the first $n$ where the formula fails.
>
> ```java
> public class EulerFormula {
>
>     static boolean isPrime(long number) {
>         if (number < 2) {
>             return false;
>         }
>
>         for (long divisor = 2; divisor * divisor <= number; divisor++) {
>             if (number % divisor == 0) {
>                 return false;
>             }
>         }
>
>         return true;
>     }
>
>     public static void main(String[] args) {
>         for (long n = 0; n <= 45; n++) {
>             long value = n * n + n + 41;
>             System.out.println(n + " -> " + value + " prime: " + isPrime(value));
>         }
>     }
> }
> ```

Testing found this failure only because we tested far enough. Some claims first fail at numbers far too big to reach by brute force.

## What a proposition is

Before you can prove anything, you need something that *can* be true or false.

A sentence that is definitely either true or false (not both, not "it depends") is a **proposition**.

These are propositions:

- "2 + 3 = 5." (true)
- "7 is an even number." (false)
- "Every even number greater than 2 is the sum of two primes." (nobody knows yet, but it is one or the other)

These are not:

- "Close the door." (an instruction, not a claim)
- "Is 9 prime?" (a question)
- "$x + 1 = 4$." (depends on what $x$ is, so on its own it isn't true or false)

That last one is worth remembering. A sentence with an unknown in it, like $x + 1 = 4$, becomes a proposition only once you fill in $x$ or say something like "for every $x$" or "for some $x$". Those are called predicates and quantifiers, and they're the topic of the next lesson.

Analogy: a proposition is like a Java `boolean` value. A sentence with a free variable is more like a method `boolean check(int x)`: no value until you call it.

> **Try it:** Decide which of these are propositions. For those that are, say whether they're true.
> 1. "100 is divisible by 7."
> 2. "Please compile the project."
> 3. "$y^2 \geq 0$."
> 4. "There is a largest prime number."
>
> (Answers: 1 is a proposition and false. 2 is not. 3 depends on $y$, so not on its own. 4 is a proposition and false; there are infinitely many primes.)

## Axioms: where proofs start

Every proof has to start somewhere. You can't prove everything from nothing, so mathematics picks a few starting facts that everyone agrees to accept without proof. Those are **axioms**. For this course, you can take the ordinary facts of arithmetic and algebra as axioms: you can add, multiply, move terms across an equals sign, and so on, without justifying each step.

From the axioms, you use **logical deductions**: steps that are guaranteed to take you from true statements to true statements. The best-known one is called **modus ponens**: if you know $P$ is true, and you know "if $P$ then $Q$" is true, you may conclude $Q$.

Building everything from axioms by deductions is called the **axiomatic method**. Think of it as a build system. The axioms are the libraries you trust. Each deduction is a compile step. A proof is a successful build: if every step compiles, the result is sound.

## Theorems, lemmas and corollaries

Once something is proved, it gets a name. Mathematicians use three labels, and they mean the same thing logically (all three are proved true). The difference is how important each one is.

- A **theorem** is an important result, the main point.
- A **lemma** is a smaller result proved mainly to help prove something bigger. Like a helper method.
- A **corollary** is a result that follows quickly from a theorem you just proved. Like a convenience method that just calls the big one.

A claim that hasn't been proved yet but is believed true is a **conjecture**. The "every even number greater than 2 is the sum of two primes" claim from earlier is a famous one: Goldbach's conjecture.

## Implication: "if P, then Q"

Most theorems have the shape "if this, then that." For example: "If $n$ is odd, then $n^2$ is odd."

In logic, "if $P$ then $Q$" is called an **implication**, written $P \implies Q$. $P$ is the **hypothesis** (or premise), and $Q$ is the **conclusion**.

When exactly is $P \implies Q$ true? Here is its **truth table**, which lists every combination:

| $P$ | $Q$ | $P \implies Q$ |
|---|---|---|
| T | T | T |
| T | F | **F** |
| F | T | T |
| F | F | T |

The only way an implication is false is when the hypothesis is true and the conclusion is false. That's the one case where a promise gets broken.

An analogy helps. Your boss says: "If you finish the panel by Friday, you get a bonus."

- You finish, you get the bonus. Promise kept.
- You finish, no bonus. Promise broken. This is the false row.
- You don't finish, you get a bonus anyway. The boss didn't break the promise; they were just generous.
- You don't finish, no bonus. Promise kept.

### Vacuous truth

The last two rows surprise people. When $P$ is false, $P \implies Q$ counts as true no matter what $Q$ is. This is called **vacuous truth**: the statement is true because it never gets tested.

"If 2 + 2 = 5, then I am the king of Wisconsin" is a true implication. The hypothesis never happens, so the promise can never be broken.

This shows up in code all the time:

```java
boolean allPassed = true;

for (TestResult result : results) {
    if (!result.passed()) {
        allPassed = false;
    }
}
```

If `results` is empty, `allPassed` stays `true`. "Every test in the list passed" is vacuously true for an empty list. Java's `stream().allMatch(...)` behaves the same way: it returns `true` on an empty stream.

> **Try it:** Fill in whether each implication is true or false.
> 1. "If 3 is even, then 3 is prime."
> 2. "If 4 is even, then 4 is prime."
> 3. "If 5 is odd, then 5 is prime."
> 4. "If 9 is a multiple of 2, then 9 is a multiple of 4."
>
> (Answers: 1 true, vacuously. 2 false: true hypothesis, false conclusion. 3 true. 4 true, vacuously.)

### Implication is not cause

In everyday speech, "if... then" suggests cause. In logic, $P \implies Q$ only says "it never happens that $P$ is true and $Q$ is false." "If the sky is blue, then $2+2=4$" is a true implication.

### The converse is a different claim

Swapping the two sides gives the **converse**: $Q \implies P$. The converse is *not* the same claim and can have a different truth value.

"If an animal is a dog, then it has four legs" is (mostly) true. Its converse, "if an animal has four legs, then it is a dog," is false: cats exist. Confusing an implication with its converse is one of the most common mistakes in proofs.

## If and only if

Sometimes both directions hold. "$P$ if and only if $Q$" means $P \implies Q$ *and* $Q \implies P$. It's written $P \iff Q$, and often shortened to **iff**.

| $P$ | $Q$ | $P \iff Q$ |
|---|---|---|
| T | T | T |
| T | F | F |
| F | T | F |
| F | F | T |

An iff is true exactly when $P$ and $Q$ have the same truth value. In Java terms, it's `p == q` for two booleans.

Example: "An integer $n$ is even if and only if $n^2$ is even." To prove an iff, you prove two implications, one each way. Lesson 3 covers that in detail.

## Your first proof: odd plus odd is even

Time to prove something. The claim:

**Theorem.** The sum of any two odd integers is even.

First, pin down the words. A proof can only be as precise as its definitions.

- An integer $n$ is **even** if $n = 2k$ for some integer $k$.
- An integer $n$ is **odd** if $n = 2k + 1$ for some integer $k$.

Now rewrite the claim as an implication: "If $a$ and $b$ are odd integers, then $a + b$ is even."

The plan for proving "if $P$ then $Q$" directly is: **assume $P$ is true, then show $Q$ follows.** This is a **direct proof**. You don't need to worry about the case where $P$ is false; we saw above that the implication is automatically true there.

**Proof.** Assume $a$ and $b$ are odd integers. By the definition of odd, there are integers $j$ and $k$ with

$$a = 2j + 1 \quad \text{and} \quad b = 2k + 1.$$

Adding them gives

$$a + b = (2j + 1) + (2k + 1) = 2j + 2k + 2 = 2(j + k + 1).$$

Since $j$ and $k$ are integers, $j + k + 1$ is an integer too. So $a + b$ is 2 times an integer, which is the definition of even. $\blacksquare$

(The square $\blacksquare$ marks the end of a proof. You'll also see "QED".)

Notice a few things:

1. **Different letters for different unknowns.** We used $j$ for $a$ and $k$ for $b$. Using $k$ for both would secretly assume $a = b$, and the proof would only cover adding a number to itself. That's a real and common bug, like reusing one variable for two loop counters.
2. **Every step has a reason.** The definition, then algebra (our axioms), then the definition again.
3. **It covers every case.** No examples were used. $a$ and $b$ stand for *any* odd integers.

> **Try it:** Prove these the same way. Write the definitions first, then the algebra.
> 1. The sum of two even integers is even.
> 2. The sum of an even integer and an odd integer is odd.
> 3. The product of two odd integers is odd. (Hint: multiply $(2j+1)(2k+1)$ out and pull a 2 out of everything but the last term.)

## Why examples aren't proofs (but are still useful)

Checking $3 + 5 = 8$ and $7 + 11 = 18$ doesn't prove the theorem. But examples are useful in two ways:

- **Before a proof**, they help you see *why* something is true and find the pattern.
- **Against a claim**, a single example can *disprove* it. One case where the claim fails is a **counterexample**, and one is enough. $n = 40$ was a counterexample to "the formula always gives primes."

So: to prove "for all," you need an argument. To disprove "for all," you need one counterexample.

## How to write a proof well

A proof is writing, not just algebra. Someone else (often you, three weeks later) has to read it and be convinced. Some habits that help:

- **State what you're proving.** Write the claim at the top, ideally as an implication.
- **Say which method you're using.** "We use a direct proof" or "We assume the hypothesis." It's like a comment at the top of a method telling the reader what it does.
- **Define your terms and your variables.** "Let $a = 2j + 1$ where $j$ is an integer." Never let a letter appear without introducing it.
- **Keep the steps in a logical order,** with a short reason where a step isn't obvious.
- **Use full sentences.** Math symbols are part of sentences. "Since $j$ is an integer, so is $j+1$" reads better than a bare string of equations.
- **Don't skip the step you're unsure about.** If a step feels hand-wavy, that's usually where the mistake is.
- **Say when you're done** and that the claim follows.

A good proof reads like good code: clear names, one idea per line.

## Key terms

- **Proof**: an argument showing a claim holds in every case it covers.
- **Proposition**: a statement that is either true or false.
- **Axiom**: a starting fact accepted without proof.
- **Logical deduction**: a step that takes true statements to a true statement; **modus ponens** is "from $P$ and $P \implies Q$, conclude $Q$."
- **Theorem / lemma / corollary**: a proved result that's important / a helper / a quick consequence.
- **Conjecture**: a claim believed true but not yet proved.
- **Implication** ($P \implies Q$): false only when $P$ is true and $Q$ is false.
- **Hypothesis / conclusion**: the "if" part and the "then" part of an implication.
- **Vacuous truth**: an implication with a false hypothesis is true.
- **Converse**: $Q \implies P$, a different claim from $P \implies Q$.
- **If and only if** ($P \iff Q$): true when $P$ and $Q$ have the same truth value.
- **Direct proof**: assume the hypothesis, then show the conclusion follows.
- **Counterexample**: a single case that shows a "for all" claim is false.

## Going further

This lesson follows MIT's *Mathematics for Computer Science* (Lehman, Leighton and Meyer), Chapter 1, "What is a Proof?": sections 1.1 (propositions), 1.3 and 1.4 (the axiomatic method), 1.5 (proving an implication) and 1.9 (good proofs in practice). The truth table for implication is in Chapter 3, section 3.1. On MIT OpenCourseWare, 6.042J / 6.1200J's first lecture, "Introduction and Proofs", covers the same ground with more examples.
