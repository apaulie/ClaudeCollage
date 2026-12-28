## More than one way in

In lesson 1 you proved things directly: assume the hypothesis, push forward until you reach the conclusion. That works well when the hypothesis gives you something concrete to work with, like "$a = 2j + 1$."

But some claims don't open up that way. Try proving "if $n^2$ is even, then $n$ is even" directly. You'd start with $n^2 = 2k$ and then need to take a square root of $2k$, which gets you nowhere.

This lesson gives you three more tools:

1. **Proof by contrapositive**: prove an equivalent claim that's easier.
2. **Proof by contradiction**: assume the claim is false and show that breaks something.
3. **Proof by cases**: split the problem into a few pieces and handle each one.

Then you'll see how to prove an "if and only if," and the mistakes that most often sink a proof.

Analogy: these are like debugging strategies. Trace forward from the input, work backward from the bad output, or split the input space and check each part.

## Proof by contrapositive

Last lesson showed that $P \implies Q$ is equivalent to its **contrapositive**, $\neg Q \implies \neg P$. They're true in exactly the same rows of the truth table.

So if proving $P \implies Q$ directly is awkward, you can prove $\neg Q \implies \neg P$ directly instead. Proving one proves the other.

### Worked example

**Claim.** For any integer $n$: if $n^2$ is even, then $n$ is even.

The contrapositive is: if $n$ is **not** even, then $n^2$ is **not** even. For integers, "not even" means odd. So:

**Contrapositive.** If $n$ is odd, then $n^2$ is odd.

That's easy to prove directly, because "odd" hands you a formula.

**Proof.** We prove the contrapositive. Assume $n$ is odd, so $n = 2k + 1$ for some integer $k$. Then

$$n^2 = (2k + 1)^2 = 4k^2 + 4k + 1 = 2(2k^2 + 2k) + 1.$$

Since $2k^2 + 2k$ is an integer, $n^2$ is odd. So the contrapositive holds, and therefore the original claim holds too. $\blacksquare$

Notice the first sentence: "We prove the contrapositive." Always tell the reader which method you're using. Otherwise they'll think you proved something different from what you claimed.

### When to reach for it

A good sign that contrapositive will help: the *conclusion*, once negated, gives you something concrete to work with. "$n$ is not even" gives you $n = 2k + 1$. "$n^2$ is even" gave you nothing useful about $n$.

> **Try it:** Prove by contrapositive: for any integer $n$, if $3n + 2$ is odd, then $n$ is odd. (Start: "Assume $n$ is even, so $n = 2k$...")

> **Try it:** Prove by contrapositive: for integers $a$ and $b$, if $ab$ is odd, then $a$ and $b$ are both odd. (Careful: the negation of "$a$ and $b$ are both odd" is "$a$ is even **or** $b$ is even," by De Morgan's law. You'll need to handle each of those, which is a peek at proof by cases.)

## Proof by contradiction

Here's a different idea. To prove $P$, assume $P$ is **false**, then show that leads to something impossible: a statement that is both true and false. Since the logic is sound, the only thing that can be wrong is your assumption. So $P$ must be true.

That impossible statement is a **contradiction**, and the method is **proof by contradiction** (also called **indirect proof**, or by its Latin name, *reductio ad absurdum*).

Analogy: it's like a detective's alibi check. "Suppose the suspect did it. Then they were in Madison at 9 PM. But the toll records put them in Chicago at 9 PM. They can't be in two places, so the suspect didn't do it."

The shape of the proof:

1. "Suppose, for contradiction, that $P$ is false."
2. Reason from that until you reach some statement $C$ and also $\neg C$.
3. "This is a contradiction, so $P$ must be true."

### The classic: $\sqrt{2}$ is irrational

A **rational** number is one you can write as a fraction $\frac{a}{b}$ with integers $a$ and $b$, $b \neq 0$. An **irrational** number is a real number that isn't rational.

**Theorem.** $\sqrt{2}$ is irrational.

You can't prove this by checking: there are infinitely many fractions to try. And it's hard to prove directly, because "irrational" is a *not* (not a fraction). Contradiction lets you turn that "not" into an assumption you can use.

**Proof.** Suppose, for contradiction, that $\sqrt{2}$ is rational. Then we can write

$$\sqrt{2} = \frac{a}{b}$$

where $a$ and $b$ are integers, $b \neq 0$, and the fraction is in **lowest terms**: $a$ and $b$ have no common factor bigger than 1. (Any fraction can be reduced to lowest terms, so this costs nothing.)

Square both sides and multiply by $b^2$:

$$2 = \frac{a^2}{b^2} \quad \text{so} \quad a^2 = 2b^2.$$

So $a^2$ is even. By the claim we proved by contrapositive above, $a$ is even too. Write $a = 2c$ for some integer $c$. Substituting:

$$(2c)^2 = 2b^2 \quad \text{so} \quad 4c^2 = 2b^2 \quad \text{so} \quad b^2 = 2c^2.$$

So $b^2$ is even, and by the same claim, $b$ is even.

Now both $a$ and $b$ are even, so 2 is a common factor. But we chose the fraction in lowest terms, with no common factor bigger than 1. That's a contradiction. So our assumption was false, and $\sqrt{2}$ is irrational. $\blacksquare$

Look at how the pieces fit:

- The earlier result ("if $n^2$ is even then $n$ is even") was used twice. It acted as a **lemma**, a helper result. Proofs build on each other like methods calling methods.
- The "lowest terms" condition was added at the start on purpose, so there'd be something to contradict. Picking what to assume is part of the skill.

> **Try it:** Rewrite the $\sqrt{2}$ proof from memory on paper, without looking. Mark each step with its reason: "assumption," "algebra," "the lemma," or "definition." If you get stuck, that's the step to reread.

### Contradiction versus contrapositive

The two are related but not the same.

- **Contrapositive** proves $P \implies Q$ by assuming $\neg Q$ and reaching $\neg P$. You know exactly where you're heading.
- **Contradiction** assumes the whole claim is false and reaches *any* impossible thing. You don't know in advance which contradiction you'll hit.

If a contradiction proof ends with "...so $\neg P$, but we assumed $P$," it was really a contrapositive proof in disguise. That's fine, but the contrapositive version is usually cleaner to read.

> **Try it:** Prove by contradiction that there is no largest integer. (Suppose there is one, call it $N$. What can you say about $N + 1$?)

## Proof by cases

Sometimes a claim is easy once you know a little more. "Is $n$ even or odd?" "Is $x$ positive, zero or negative?" If you can split every possibility into a few groups, and prove the claim in each group, you've proved it everywhere. That's **proof by cases**.

The one rule: **the cases must cover every possibility.** If you miss one, the proof has a hole, like a `switch` statement without a `default` that silently ignores an input.

### Worked example

**Claim.** For every integer $n$, $n^2 + n$ is even.

**Proof.** Every integer is even or odd, so we take two cases.

*Case 1: $n$ is even.* Then $n = 2k$ for some integer $k$, and

$$n^2 + n = 4k^2 + 2k = 2(2k^2 + k),$$

which is even.

*Case 2: $n$ is odd.* Then $n = 2k + 1$ for some integer $k$, and

$$n^2 + n = (4k^2 + 4k + 1) + (2k + 1) = 4k^2 + 6k + 2 = 2(2k^2 + 3k + 1),$$

which is even.

The two cases cover every integer, so $n^2 + n$ is always even. $\blacksquare$

(There's a slicker proof: $n^2 + n = n(n + 1)$, the product of two consecutive integers, and one of any two consecutive integers is even. Finding a slicker proof is nice, but a correct proof by cases is still a correct proof.)

Here's a quick way to build confidence before you write a proof by cases. Check small values and see if the pattern holds:

```java
public class EvenCheck {

    public static void main(String[] args) {
        for (int n = -10; n <= 10; n++) {
            int value = n * n + n;
            boolean isEven = value % 2 == 0;
            System.out.println(n + " -> " + value + " even: " + isEven);
        }
    }
}
```

This doesn't prove anything (remember $n^2 + n + 41$ from lesson 1), but if it found an odd value, you'd know the claim was false before wasting time on a proof.

> **Try it:** Prove by cases that for every integer $n$, $n^2 \bmod 4$ is either 0 or 1. (Hint: cases $n = 2k$ and $n = 2k + 1$. Expand $n^2$ and see what's left over after taking out multiples of 4.) Then explain why this means no perfect square ends in a 2 when written in base 4.

## Proving "if and only if"

An iff, $P \iff Q$, is two implications glued together: $P \implies Q$ **and** $Q \implies P$. So the most common way to prove it is to prove each direction separately.

People often label the directions with arrows: ($\Rightarrow$) for "$P$ implies $Q$" and ($\Leftarrow$) for "$Q$ implies $P$." You can use a different method for each direction.

### Worked example

**Claim.** For any integer $n$, $n$ is even if and only if $n^2$ is even.

**Proof.**

($\Rightarrow$) Assume $n$ is even, so $n = 2k$. Then $n^2 = 4k^2 = 2(2k^2)$, which is even. (Direct proof.)

($\Leftarrow$) Assume $n^2$ is even. We showed earlier, by contrapositive, that this means $n$ is even.

Both directions hold, so $n$ is even if and only if $n^2$ is even. $\blacksquare$

The big mistake to avoid: proving only one direction and calling it done. "If $n$ is even then $n^2$ is even" is half the job. It's like testing that your login accepts the right password and never checking that it rejects wrong ones.

### A chain of iffs

Sometimes you can prove an iff in one go by a chain of steps that are each reversible:

$$P \iff R_1 \iff R_2 \iff Q.$$

This only works if every link truly goes both ways. A common slip is to include a step like "square both sides," which goes only one way: $x = 3$ implies $x^2 = 9$, but $x^2 = 9$ doesn't imply $x = 3$ (it could be $-3$). If any link is one-way, prove the two directions separately instead.

> **Try it:** Prove that for any integer $n$, $n$ is odd if and only if $n + 1$ is even. Write both directions with ($\Rightarrow$) and ($\Leftarrow$) labels.

## Common mistakes

Here are the errors that show up most in first proofs. Each one is worth learning to spot in someone else's work, too: it's the same skill as code review.

### Assuming what you want to prove

This is the big one. It's also called **begging the question** or **circular reasoning**. The proof uses the conclusion as a step on the way to the conclusion.

Example of a broken proof that $\sqrt{2}$ is irrational: "Since $\sqrt{2}$ can't be written as a fraction, it's irrational." That just restates the claim. Nothing was shown.

A sneakier version: you want to prove $A = B$, so you start with "$A = B$," do some algebra and reach $0 = 0$, then declare victory. Reaching something true from your claim proves nothing: you can reach $0 = 0$ from false statements too. Start from $1 = 2$, multiply both sides by 0, and you get $0 = 0$. To fix this style of argument, run it the other way: start from something known and work toward the claim, making sure each step is valid in that direction.

### Proving the converse instead

You're asked to prove $P \implies Q$, but you assume $Q$ and show $P$. That proves $Q \implies P$, a different claim. Check your first line: does it assume the hypothesis (direct), or the negated conclusion (contrapositive)? If it assumes the conclusion, something has gone wrong.

### Proof by example

"It works for 3, 5 and 7, so it works for all odd numbers." Examples are great for building intuition and for *disproving* a claim, but they never prove a "for all."

### Missing a case

Splitting into "$x > 0$" and "$x < 0$" forgets $x = 0$. Before you start, ask yourself: does every possible input land in at least one case?

### Unjustified jumps

A step like "clearly, $b$ is even" with no reason. If it's clear, a short reason is easy to write. If you can't write one, that step may be wrong.

> **Try it:** Find the error in each "proof."
> 1. "Claim: if $x^2 > 4$ then $x > 2$. Proof: assume $x > 2$. Then $x^2 > 4$." (Proves the converse; and the claim is false anyway: try $x = -3$.)
> 2. "Claim: every integer is either positive or negative. Proof: case 1, $n > 0$, positive. Case 2, $n < 0$, negative." (Missing case $n = 0$, which is a counterexample.)
> 3. "Claim: $a^2 - b^2 = (a - b)(a + b)$. Proof: Suppose $a^2 - b^2 = (a - b)(a + b)$. Expand the right side: $a^2 - b^2 = a^2 - b^2$. True, so the claim holds." (Assumes the claim. Fix: start from $(a - b)(a + b)$ and expand to get $a^2 - b^2$.)

## Key terms

- **Proof by contrapositive**: prove $P \implies Q$ by proving $\neg Q \implies \neg P$.
- **Proof by contradiction** (indirect proof): assume the claim is false and derive something impossible.
- **Contradiction**: a statement and its negation both holding at once.
- **Rational / irrational**: can / can't be written as a fraction of integers.
- **Lowest terms**: a fraction whose top and bottom share no factor bigger than 1.
- **Proof by cases**: split all possibilities into groups that cover everything and prove the claim in each.
- **Exhaustive cases**: cases that together cover every possibility.
- **Proving an iff**: prove both directions, ($\Rightarrow$) and ($\Leftarrow$).
- **Begging the question** (circular reasoning): using the conclusion as a step in its own proof.
- **Lemma**: a helper result used inside a bigger proof.

## Going further

This lesson follows MIT's *Mathematics for Computer Science* (Lehman, Leighton and Meyer), Chapter 1, "What is a Proof?": section 1.5 (proving an implication, including by contrapositive), 1.6 (proving an "if and only if"), 1.7 (proof by cases), 1.8 (proof by contradiction, with the irrationality of $\sqrt{2}$) and 1.9 (good proofs in practice, with common mistakes). On MIT OpenCourseWare, 6.042J / 6.1200J's early lectures on proofs and proof methods go over the same techniques.
