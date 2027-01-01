## The big question

This whole lesson answers one question: **if I give my code more data, how much more work does it do?**

That's all Big-O is. It's a short way of writing down how the work grows when the input grows. By the end you'll read code and say things like "double the data, double the work" or "double the data, four times the work."

## Count steps, not seconds

Say you want to know if your code is fast. You could time it with a stopwatch. But a stopwatch measures your whole computer: how fast the CPU is, what else is running, even how warmed up Java is. The same code gives a different time on your ThinkPad than on the HP 8300.

So instead of timing, we **count steps**.

Think of moving boxes out of a garage. You don't say "it took me 40 minutes." You say "there were 40 boxes, one trip each." That count is true no matter who carries them or how fast they walk.

In code, a **step** is one small action:

- comparing two numbers (`a == b`, `a < b`)
- setting a variable (`total = 0`)
- reading one slot of an array (`numbers[3]`)
- adding two numbers (`total + 5`)

We pretend every one of these costs **exactly 1 step**. That isn't quite true on a real computer, but it's close enough, and it makes counting easy.

(Textbooks call this pretend computer the "RAM model." You don't need the name. The whole idea is: every small action costs 1.)

## The input size, $n$

The number of steps depends on how much data you hand the code. Adding up 10 numbers takes fewer steps than adding up a million.

So we give the size of the input a letter: $n$.

- For an array, $n$ is how many items it has.
- For a string, $n$ is how many characters it has.

Here's code that adds up an array:

```java
public static long sum(int[] numbers) {
    long total = 0;

    for (int index = 0; index < numbers.length; index++) {
        total += numbers[index];
    }

    return total;
}
```

Count just the additions, `total += numbers[index]`. There's one for each item:

| Items in the array ($n$) | Additions |
|---|---|
| 1 | 1 |
| 2 | 2 |
| 4 | 4 |
| 10 | 10 |
| 1,000 | 1,000 |

The pattern: the work is $n$. Double the array, double the work. That's called **linear**, because if you drew it as a graph it would be a straight line.

> **Try it:** On paper, count the steps `sum` does on the array `{5, 3, 9}`. Count every `index < numbers.length` check (including the last one that stops the loop) and every addition. Then do it for a 6-item array. How much did the count grow?

## The worst case

Here's code that looks for a number in an array, one item at a time. It's called **linear search**.

```java
public static int linearSearch(int[] numbers, int target) {
    for (int index = 0; index < numbers.length; index++) {
        if (numbers[index] == target) {
            return index;
        }
    }

    return -1;
}
```

How many comparisons does it make? It depends on where the target is. Take the array `{4, 8, 15, 16, 23, 42}`, which has 6 items:

| Looking for | Where it is | Comparisons |
|---|---|---|
| 4 | first | 1 |
| 16 | fourth | 4 |
| 42 | last | 6 |
| 7 | not there | 6 |

Same code, same array, anywhere from 1 to 6 comparisons.

When we describe code, we almost always use the **worst case**: the most work it could ever do. Here that's 6, which is $n$.

Why the worst case? Because it's a promise: "it will never take more than this." When you plan your drive to work, you plan for traffic, not for the one day every light was green.

## Big-O: keep the biggest part

Real step counts get messy. You might count some code and get:

$$3n^2 + 5n + 2$$

That means "3 times $n$ squared, plus 5 times $n$, plus 2." Messy formulas like that are hard to compare, so Big-O cleans them up with two rules.

**Rule 1: keep only the biggest part.** Watch each part as $n$ grows:

| $n$ | $3n^2$ | $5n$ | $2$ | total |
|---|---|---|---|---|
| 1 | 3 | 5 | 2 | 10 |
| 10 | 300 | 50 | 2 | 352 |
| 100 | 30,000 | 500 | 2 | 30,502 |
| 1,000 | 3,000,000 | 5,000 | 2 | 3,005,002 |

At $n = 1{,}000$ the $3n^2$ part is almost the whole total. The $5n$ and the $2$ are crumbs. So we throw the crumbs away and keep $3n^2$.

**Rule 2: drop the number in front.** $3n^2$ and $n^2$ grow the same way: double $n$ and both get 4 times bigger. The 3 only depends on small details, like exactly how you counted. So we drop it and keep $n^2$.

What's left is written $O(n^2)$, said "big O of n squared." It means: **the work grows like $n^2$**.

An analogy: if someone asks how far away Chicago is, you say "about 150 miles." You don't say "147.3 miles, plus the length of my driveway." Big-O is the "about" answer, and it's the one that matters for planning.

> **Try it:** Clean up each of these with the two rules: $7n + 20$, then $n^2 + 100n$, then $4$. (The last one has no $n$ at all. What do you think its Big-O is?)

## The common growth rates

A few growth rates come up over and over. The clearest way to feel the difference is to see what happens when the input **doubles**:

| Big-O | Name | If the data doubles, the work... | Example |
|---|---|---|---|
| $O(1)$ | constant | stays the same | read `numbers[5]` |
| $O(\log n)$ | logarithmic | goes up by 1 step | binary search (below) |
| $O(n)$ | linear | doubles | add up an array |
| $O(n \log n)$ | "n log n" | a bit more than doubles | good sorting methods |
| $O(n^2)$ | quadratic | goes up 4 times | compare every pair |
| $O(2^n)$ | exponential | gets squared | try every combination |

Now put real numbers on it. Say the array has a million items and the computer does a billion steps a second:

| Big-O | Steps for a million items | Time |
|---|---|---|
| $O(1)$ | 1 | instant |
| $O(\log n)$ | about 20 | instant |
| $O(n)$ | 1,000,000 | 1 millisecond |
| $O(n \log n)$ | about 20,000,000 | 20 milliseconds |
| $O(n^2)$ | 1,000,000,000,000 | about 17 minutes |

Look at the last two rows. Same computer, same data: 20 milliseconds or 17 minutes. A faster computer won't close that gap. Better code will. That's why interviews ask about Big-O.

## Reading loops

Most of the work in code happens in loops. Here's how to read them.

**One loop over the data: $O(n)$.** The `sum` method above. The loop runs once per item.

**Two loops, one after the other: still $O(n)$.** Loop over the array once, then loop over it again: $n + n = 2n$. Drop the 2. Still $O(n)$.

**A loop inside a loop: usually $O(n^2)$.** This checks whether any number shows up twice:

```java
public static boolean hasDuplicate(int[] numbers) {
    for (int first = 0; first < numbers.length; first++) {
        for (int second = first + 1; second < numbers.length; second++) {
            if (numbers[first] == numbers[second]) {
                return true;
            }
        }
    }

    return false;
}
```

It compares every pair of items. Here's the count written out for an array of 5 items with no duplicates (the worst case). Each row is one trip through the outer loop:

| `first` | `second` goes through | Comparisons |
|---|---|---|
| 0 | 1, 2, 3, 4 | 4 |
| 1 | 2, 3, 4 | 3 |
| 2 | 3, 4 | 2 |
| 3 | 4 | 1 |
| 4 | (nothing) | 0 |
| | **total** | **10** |

Now more sizes:

| $n$ | Comparisons |
|---|---|
| 5 | 10 |
| 10 | 45 |
| 100 | 4,950 |
| 1,000 | 499,500 |

Going from 100 to 1,000 items (10 times more data) made about 100 times more work. That's the sign of $n^2$. (The exact count is about half of $n^2$, but the half is a number in front, so Rule 2 drops it.)

**A loop that doesn't depend on $n$: $O(1)$.** A loop that always runs 10 times does 10 steps whether the array has 5 items or 5 million. That's constant.

> **Try it:** What is the Big-O of this method? Make a small table: how many times does `count++` run when `n` is 1, 2 and 100?
>
> ```java
> public static int countPairs(int n) {
>     int count = 0;
>
>     for (int outer = 0; outer < n; outer++) {
>         for (int inner = 0; inner < 10; inner++) {
>             count++;
>         }
>     }
>
>     return count;
> }
> ```

## Logarithms: counting halvings

"Logarithm" sounds scary, but here it means one simple thing: **how many times can you cut a number in half before you get down to 1?** We write that as $\log_2 n$, or just $\log n$.

Here's 16, written out:

| Halving | Number left |
|---|---|
| start | 16 |
| 1 | 8 |
| 2 | 4 |
| 3 | 2 |
| 4 | 1 |

Four halvings, so $\log_2 16 = 4$.

Now look how slowly the count grows:

| $n$ | Halvings to reach 1 |
|---|---|
| 16 | 4 |
| 1,000 | about 10 |
| 1,000,000 | about 20 |
| 1,000,000,000 | about 30 |

A billion only takes 30 halvings. Doubling $n$ adds just **one** more halving.

Think of a tournament bracket. 64 teams play down to 1 champion in 6 rounds, because every round knocks out half the teams. With 128 teams it takes 7 rounds. Twice the teams, one more round.

So whenever code **cuts its problem in half each step**, it's $O(\log n)$, and that's very fast.

> **Try it:** On paper, halve 100 until you reach 1, rounding down each time (100, 50, 25, 12, ...). How many halvings did it take? Then check: $2^6 = 64$ and $2^7 = 128$. Why does your answer land between 6 and 7?

## Binary search: halving in action

Linear search checks items one by one. If the array is **sorted**, you can do far better.

Think about finding a word in a paper dictionary. You don't start at page 1. You open to the middle, see you're at "M", and your word starts with "D", so it must be in the first half. You never look at the second half again. Then you split the first half, and so on.

**Binary search** does exactly that. It keeps track of the range where the target could be (from `low` to `high`), checks the middle, and throws away the half that can't have it.

```java
public static int binarySearch(int[] sortedNumbers, int target) {
    int low = 0;
    int high = sortedNumbers.length - 1;

    while (low <= high) {
        int middle = low + (high - low) / 2;
        int middleValue = sortedNumbers[middle];

        if (middleValue == target) {
            return middle;
        }

        if (middleValue < target) {
            low = middle + 1;
        } else {
            high = middle - 1;
        }
    }

    return -1;
}
```

**Worked example.** Search for 23 in this sorted array:

| Index | 0 | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|---|
| Value | 4 | 8 | 15 | 16 | 23 | 42 | 50 |

| Round | `low` | `high` | `middle` | Value there | What happens |
|---|---|---|---|---|---|
| 1 | 0 | 6 | 3 | 16 | 16 is less than 23, so look right: `low = 4` |
| 2 | 4 | 6 | 5 | 42 | 42 is more than 23, so look left: `high = 4` |
| 3 | 4 | 4 | 4 | 23 | found it, return 4 |

Three rounds for 7 items. On a million sorted items binary search needs about 20 rounds, where linear search might need a million. It halves the range every round, so it's $O(\log n)$.

Two things to know:

- The array **must be sorted**. On an unsorted array it gives wrong answers, with no error to warn you.
- `low + (high - low) / 2` finds the middle the safe way. The simpler `(low + high) / 2` can break on huge arrays, because adding two big `int`s can go past the largest number an `int` can hold.

> **Try it:** Make your own trace table, like the one above, for searching the same array for 5. How many rounds run before `low` passes `high`, and what does the method return?

## Two more symbols you'll see

Books and interviews use two other symbols. You only need the rough idea:

- $O$ (Big-O) means "grows **no faster** than." It's a ceiling.
- $\Omega$ (Big-Omega) means "grows **at least as fast** as." It's a floor.
- $\Theta$ (Big-Theta) means "grows **exactly like**." Ceiling and floor together.

In everyday talk, and in most interviews, people just say Big-O and mean "exactly like." That's fine.

One mix-up to avoid: "worst case" and "Big-O" are different things. Worst case picks **which input** you look at (say, the target is missing). Big-O describes **how the count grows**. You can give the Big-O of the best case too: linear search's best case is $O(1)$, when the target is first.

## Key terms

- **Step:** one small action, like a comparison or an addition, counted as 1.
- **Input size ($n$):** how much data the code gets, such as the length of an array.
- **Worst case:** the most steps the code could ever take on an input of size $n$.
- **Big-O:** how the step count grows as $n$ grows, keeping only the biggest part and dropping the number in front.
- **Linear, $O(n)$:** double the data, double the work.
- **Quadratic, $O(n^2)$:** double the data, four times the work.
- **Logarithm, $\log n$:** how many times you can halve $n$ before reaching 1.
- **Binary search:** finding a value in a sorted array by checking the middle and throwing away half each round, in $O(\log n)$.

## Going further

- The Tech Interview Handbook's algorithms introduction and its Big-O cheat sheet: short, with tables like the ones here for common structures.
- Pat Morin, *Open Data Structures* (Java edition), Section 1.3, "Mathematical Background", for the formal definition of Big-O (written with constants $c$ and $n_0$), once this version feels easy.
- Tim Roughgarden, *Algorithms Illuminated, Part 1*, Chapter 2, "Asymptotic Notation", which walks through the formal proofs step by step.
