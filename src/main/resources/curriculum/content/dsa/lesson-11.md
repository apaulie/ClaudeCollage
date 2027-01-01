## Don't solve the same thing twice

**Dynamic programming** (DP) has a scary name for a simple idea: **if you'll need the same answer more than once, work it out once and write it down.**

Here's the classic illustration. Write $1 + 1 + 1 + 1 + 1$ on a piece of paper and ask someone what it adds up to. They count: 5. Now write another $+ 1$ at the end. They say 6 straight away. They didn't recount the first five; they remembered the answer. That's dynamic programming.

(The name is old and misleading. It comes from the 1950s and has nothing to do with "dynamic" in the everyday sense. Think of it as "remembering answers to smaller problems.")

## The problem: Fibonacci the slow way

The **Fibonacci numbers** start 0, 1, and each one after that is the sum of the two before it:

| $n$ | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| $F(n)$ | 0 | 1 | 1 | 2 | 3 | 5 | 8 | 13 |

That definition turns straight into a recursive method (lesson 7):

```java
public static long fibonacci(int n) {
    if (n <= 1) {
        return n;
    }

    long previous = fibonacci(n - 1);
    long beforeThat = fibonacci(n - 2);

    return previous + beforeThat;
}
```

It's correct, and it's terribly slow. Draw the calls for `fibonacci(5)`. Each call makes two more:

```text
                    f(5)
                 /        \
             f(4)          f(3)
            /    \         /   \
        f(3)     f(2)   f(2)   f(1)
        /  \     /  \   /  \
     f(2) f(1) f(1) f(0) f(1) f(0)
     /  \
  f(1) f(0)
```

Count how many times each one gets worked out:

| Call | Times computed |
|---|---|
| `f(4)` | 1 |
| `f(3)` | 2 |
| `f(2)` | 3 |
| `f(1)` | 5 |
| `f(0)` | 3 |

`f(2)` is worked out from scratch three separate times, getting the same answer each time. And it gets worse fast:

| $n$ | Total calls |
|---|---|
| 5 | 15 |
| 10 | 177 |
| 20 | 21,891 |
| 30 | 2,692,537 |
| 40 | 331,160,281 |

The calls roughly double each time $n$ goes up by 1 or 2. That's exponential growth (lesson 1): `fibonacci(50)` would take minutes.

> **Try it:** Add a `static int callCount` field, add one to it at the start of `fibonacci`, and print it for $n$ = 10, 20 and 30. Check your numbers against the table.

## Fix 1: write answers down (memoization)

The fix: the first time you work out `f(k)`, save it in a notebook. Every time after that, look it up instead of redoing it. That's called **memoization** (from "memo", as in a note to yourself).

```java
public static long fibonacci(int n) {
    Map<Integer, Long> notebook = new HashMap<>();

    return fibonacciWithNotes(n, notebook);
}

private static long fibonacciWithNotes(int n, Map<Integer, Long> notebook) {
    if (n <= 1) {
        return n;
    }

    if (notebook.containsKey(n)) {
        return notebook.get(n);
    }

    long previous = fibonacciWithNotes(n - 1, notebook);
    long beforeThat = fibonacciWithNotes(n - 2, notebook);
    long answer = previous + beforeThat;

    notebook.put(n, answer);

    return answer;
}
```

It's the same recursion with two lines added: check the notebook before working, and write in it after.

Now each `f(k)` is computed once. There are only $n$ different values of $k$, and each one does a constant amount of work besides its two calls, so the whole thing is $O(n)$. Here's the difference:

| $n$ | Calls without notes | Values computed with notes |
|---|---|---|
| 10 | 177 | 9 |
| 30 | 2,692,537 | 29 |
| 40 | 331,160,281 | 39 |

From hundreds of millions down to 39. This is the whole trick of dynamic programming.

## Fix 2: fill in a table from the bottom (tabulation)

Memoization works from the top: start with the big problem and let recursion ask for the smaller ones. You can also go the other way: start from the smallest answers and build up. That's called **tabulation** (filling in a table) or **bottom-up**.

```java
public static long fibonacci(int n) {
    if (n <= 1) {
        return n;
    }

    long[] answers = new long[n + 1];
    answers[0] = 0;
    answers[1] = 1;

    for (int index = 2; index <= n; index++) {
        answers[index] = answers[index - 1] + answers[index - 2];
    }

    return answers[n];
}
```

You fill the table left to right, and every slot only needs slots already filled:

| index | 0 | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|---|
| answers | 0 | 1 | 0+1 = **1** | 1+1 = **2** | 1+2 = **3** | 2+3 = **5** | 3+5 = **8** |

No recursion, so no risk of a `StackOverflowError`, and it's easy to see it's $O(n)$: one loop.

One more step: notice each slot only looks back two places. You don't need the whole table, just the last two answers. Keep two variables and the memory drops from $O(n)$ to $O(1)$. That's a common follow-up question in interviews.

| | Plain recursion | Memoization (top down) | Tabulation (bottom up) |
|---|---|---|---|
| Time | exponential | $O(n)$ | $O(n)$ |
| Memory | $O(n)$ call stack | $O(n)$ notebook plus stack | $O(n)$ table, or $O(1)$ with two variables |
| Feels like | the definition | the definition, plus a notebook | filling in a spreadsheet |

> **Try it:** Rewrite the tabulation version to use two variables, `previous` and `current`, instead of an array. Trace it for $n = 6$ with a table showing both variables after each pass.

## When does DP apply?

Two signs tell you a problem wants dynamic programming:

1. **The big answer is built from answers to smaller versions of the same problem.** For Fibonacci, $F(n)$ comes from $F(n-1)$ and $F(n-2)$.
2. **Those smaller versions overlap**: the same one is needed over and over. That's what made the plain recursion slow.

Without sign 2, plain recursion is fine: merge sort (lesson 7) splits into halves that never overlap, so there's nothing to remember.

Interview problems that ask "how many ways...", "what's the fewest...", "what's the most..." or "is it possible to..." are often DP, especially when the choices at each step depend on earlier choices.

## Example: climbing stairs

"A staircase has $n$ steps. You can climb 1 or 2 steps at a time. How many different ways can you reach the top?"

Start by trying small cases by hand:

| Steps | Ways | The ways |
|---|---|---|
| 1 | 1 | 1 |
| 2 | 2 | 1+1, 2 |
| 3 | 3 | 1+1+1, 1+2, 2+1 |
| 4 | 5 | 1+1+1+1, 1+1+2, 1+2+1, 2+1+1, 2+2 |

Now the key question for every DP problem: **what was the last move?** To stand on step $n$, your last move was either a 1-step from step $n-1$, or a 2-step from step $n-2$. Those are the only two options, and they never overlap. So:

$$\text{ways}(n) = \text{ways}(n-1) + \text{ways}(n-2)$$

Check it: $\text{ways}(4) = \text{ways}(3) + \text{ways}(2) = 3 + 2 = 5$. It matches the table. (It's Fibonacci again, shifted over by one.)

That formula, the answer in terms of smaller answers, is called the **recurrence**. Finding it is the hard part of any DP problem. Once you have it, the code is the same table-filling loop as Fibonacci.

## Example: the fewest coins

A harder one. "You have coins worth 1, 3 and 4 cents. What's the fewest coins that add up to 6 cents?"

The greedy idea, "always grab the biggest coin that fits", gives $4 + 1 + 1$: three coins. But $3 + 3$ is only two. Greedy fails, so you need something smarter.

**The last-move question again:** what was the last coin added? It was a 1, a 3 or a 4. If the last coin was a 3, then before it you had 3 cents, made the best way possible. So:

$$\text{fewest}(a) = 1 + \min(\text{fewest}(a - 1),\ \text{fewest}(a - 3),\ \text{fewest}(a - 4))$$

skipping any coin bigger than $a$. And $\text{fewest}(0) = 0$: zero cents needs zero coins.

Fill in the table from 0 up to 6. For each amount, try each coin, look up the amount that's left, and keep the best:

| Amount | Try coin 1 | Try coin 3 | Try coin 4 | Fewest |
|---|---|---|---|---|
| 0 | | | | **0** |
| 1 | 1 + fewest(0) = 1 | too big | too big | **1** |
| 2 | 1 + fewest(1) = 2 | too big | too big | **2** |
| 3 | 1 + fewest(2) = 3 | 1 + fewest(0) = 1 | too big | **1** |
| 4 | 1 + fewest(3) = 2 | 1 + fewest(1) = 2 | 1 + fewest(0) = 1 | **1** |
| 5 | 1 + fewest(4) = 2 | 1 + fewest(2) = 3 | 1 + fewest(1) = 2 | **2** |
| 6 | 1 + fewest(5) = 3 | 1 + fewest(3) = 2 | 1 + fewest(2) = 3 | **2** |

The answer: 2 coins for 6 cents. The table tried every possibility without ever redoing one.

In code, the table is an array, the outer loop goes through the amounts, and an inner loop tries each coin. For an amount $A$ and $c$ kinds of coin, that's $O(A \times c)$ time.

> **Try it:** Extend the coin table to amounts 7 and 8 on paper. Then try coins 2 and 5 only, for amounts 0 to 8. Some amounts (like 1 and 3) can't be made at all. What should their table entry be, and how should "can't be made" affect the amounts that build on them?

## A recipe for DP problems

1. **Say what one entry means, in words.** "ways(n) = the number of ways to reach step n." Be exact; most DP mistakes start with a fuzzy meaning.
2. **Ask: what was the last move?** List every option for the final step.
3. **Write the recurrence**: the answer for $n$ in terms of answers for smaller inputs, one term per last-move option.
4. **Find the base cases**: the smallest inputs you can answer directly, like ways(1) = 1 or fewest(0) = 0.
5. **Fill the table** from the base cases up, so every entry you need is already there.
6. **Check on a tiny case by hand**, like the stairs table above.

In an interview, it's fine to say "the plain recursion is exponential because it repeats work; I'll memoize it" and write the recursion with a notebook first. It's often the easiest path to a correct answer, and you can convert it to a table afterward if asked.

## Key terms

- **Dynamic programming:** solving a problem by combining answers to overlapping smaller versions, working each out only once.
- **Overlapping subproblems:** the same smaller problem comes up many times.
- **Memoization:** top-down DP; recursion plus a notebook of answers already worked out.
- **Tabulation:** bottom-up DP; filling a table from the smallest cases up.
- **Recurrence:** a formula for the answer in terms of answers to smaller inputs.
- **Greedy:** always taking the choice that looks best right now; fast, but sometimes wrong, as with the coins.

## Going further

- Tech Interview Handbook, the "Dynamic programming" page, with its list of starter problems.
- NeetCode 150, the "1-D Dynamic Programming" group: Climbing Stairs, House Robber and Coin Change are good first problems, in that order.
- MIT OpenCourseWare 6.006 *Introduction to Algorithms* (Spring 2020), the dynamic programming lectures, which teach a step-by-step recipe called SRTBOT that matches the one here.
