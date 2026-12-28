## Why count steps, not seconds

Say you want to know whether your sorting method is fast. The obvious move is to time it with a stopwatch. The trouble is that the stopwatch measures a lot more than your code. It measures your CPU, your Java version, what else the machine is doing, and how warm the JIT compiler is. Run the same code on your ThinkPad and on a server and you get two different answers.

So instead of timing, you count. You count the **basic steps** the code takes: one comparison, one assignment, one array read, one addition. Each of these takes about the same small, fixed amount of time on any machine. This simplified picture of a computer, where every basic step costs one unit, is called a **model of computation** (the usual one is the **RAM model**, for "random-access machine").

The second idea is that the count depends on the input. Summing 10 numbers takes fewer steps than summing a million. So the running time is not one number but a function of the **input size**, written $n$. For an array, $n$ is its length. For a string, its number of characters.

An analogy: a recipe says "boil 5 minutes per egg." That tells you more than "this took me 15 minutes last Tuesday," because it works for any number of eggs on any stove.

## Worst case: planning for the bad day

Here is **linear search**: look through an array, one item at a time, for a target.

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

If the target is the first item, you do one comparison. If it is missing, you do $n$ comparisons. Same code, same $n$, very different counts.

Algorithm analysis usually looks at the **worst case**: the most steps the code can take on any input of size $n$. That gives you a promise: "no matter what you hand me, it takes at most this long." When you plan a commute, you plan for traffic, not for the one morning every light was green.

There is also the **best case** (rarely useful, since it is a promise about luck) and the **average case** (useful, but it needs an assumption about what inputs look like, which may not hold). Unless a reading says otherwise, "running time" means worst case.

> **Try it:** For `linearSearch` on the array `{4, 8, 15, 16, 23, 42}`, count the comparisons `numbers[index] == target` makes for target 4, target 23 and target 7. Which one is the worst case, and how does its count relate to the array's length?

## Big-O in plain words

Exact step counts get messy fast. One method might take $3n^2 + 5n + 2$ steps, another $n^2 + 100$. When $n$ is large, the $n^2$ part swamps everything else, and the constant in front depends on details like how you count a loop's increment.

So we keep only the part that matters as $n$ grows. Two rules:

1. **Drop lower-order terms.** In $3n^2 + 5n + 2$, the $5n$ and $2$ fade next to $3n^2$ once $n$ is in the thousands.
2. **Drop constant factors.** $3n^2$ and $n^2$ grow the same way: double $n$ and both quadruple.

What is left is the **order of growth**: $3n^2 + 5n + 2$ grows like $n^2$.

Three words describe how one growth rate compares with another:

- **Big-O**, $O(g(n))$: grows *no faster than* $g(n)$. An upper bound, like a speed limit.
- **Big-Omega**, $\Omega(g(n))$: grows *at least as fast as* $g(n)$. A lower bound, like a minimum speed on a highway.
- **Big-Theta**, $\Theta(g(n))$: grows *exactly like* $g(n)$, both bounds at once.

So $3n^2 + 5n + 2$ is $\Theta(n^2)$. It is also $O(n^3)$, which is true but not very useful, like saying a 10-minute drive takes "under a day." In everyday talk, people say Big-O when they mean the tight bound. That is fine, but know the difference.

## Big-O formally

The plain-words version hides one detail: "eventually" and "up to a constant." The formal definition spells both out.

$f(n) = O(g(n))$ means there are constants $c > 0$ and $n_0$ such that

$$f(n) \le c \cdot g(n) \quad \text{for every } n \ge n_0.$$

Read it as: past some starting point $n_0$, $f$ never climbs above $c$ copies of $g$. You get to pick $c$ and $n_0$. Proving a Big-O claim means finding a pair that works.

**Worked example.** Show $3n^2 + 5n + 2 = O(n^2)$.

1. Pick $n_0 = 1$, so we only care about $n \ge 1$.
2. When $n \ge 1$, we have $n \le n^2$, so $5n \le 5n^2$.
3. When $n \ge 1$, we also have $1 \le n^2$, so $2 \le 2n^2$.
4. Add them up: $3n^2 + 5n + 2 \le 3n^2 + 5n^2 + 2n^2 = 10n^2$.
5. So $c = 10$ and $n_0 = 1$ work. Done.

The other two are defined the same way:

- $f(n) = \Omega(g(n))$ means $f(n) \ge c \cdot g(n)$ for every $n \ge n_0$, for some $c > 0$ and $n_0$.
- $f(n) = \Theta(g(n))$ means both hold (usually with different constants).

For the lower bound here, $3n^2 + 5n + 2 \ge 3n^2$ for all $n \ge 1$, so $c = 3$, $n_0 = 1$ shows $\Omega(n^2)$. Both bounds hold, so it is $\Theta(n^2)$.

One mix-up to avoid: Big-O is not the same thing as worst case. Worst case picks *which input* you measure. Big-O describes *how a function grows*. You can give a Big-O for the best case too (linear search's best case is $O(1)$).

> **Try it:** On paper, show that $5n + 20 = O(n)$ by finding a $c$ and $n_0$. Then show that $n^2$ is **not** $O(n)$: what goes wrong when you try to pick $c$?

## Common growth rates

A handful of growth rates show up over and over. The table assumes a computer doing about $10^9$ basic steps per second and an input of $n = 10^6$ (a million items).

| Growth | Name | Example | Steps at $n = 10^6$ | Time at $10^9$ steps/s |
|---|---|---|---|---|
| $O(1)$ | constant | read `array[5]` | 1 | instant |
| $O(\log n)$ | logarithmic | binary search | about 20 | instant |
| $O(n)$ | linear | sum an array | $10^6$ | 1 millisecond |
| $O(n \log n)$ | linearithmic | merge sort | about $2 \times 10^7$ | 20 milliseconds |
| $O(n^2)$ | quadratic | compare every pair | $10^{12}$ | about 17 minutes |
| $O(n^3)$ | cubic | triple nested loop | $10^{18}$ | about 32 years |
| $O(2^n)$ | exponential | try every subset | $2^{1000000}$ | far longer than the universe has existed |

Look at the jump from $n \log n$ to $n^2$: 20 milliseconds versus 17 minutes, on the same machine and the same data. No faster CPU closes that gap. A better algorithm does. That is why this course exists.

## Analyzing loops

Most running times come from loops. The method: figure out how many times the loop body runs, and multiply by the cost of one run.

**One loop.** Summing an array:

```java
public static long sum(int[] numbers) {
    long total = 0;

    for (int index = 0; index < numbers.length; index++) {
        total += numbers[index];
    }

    return total;
}
```

The body does a constant amount of work and runs $n$ times. Add the constant setup and the return: $\Theta(n)$.

**Loops one after another.** Two separate loops over the array, each $\Theta(n)$, add up: $n + n = 2n$, which is still $\Theta(n)$. Sequential pieces add; the biggest one wins.

**Nested loops.** Here is a check for whether any value appears twice:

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

The inner loop's length changes each time. Count it row by row. When `first` is 0, the inner loop runs $n - 1$ times. When `first` is 1, $n - 2$ times. And so on down to 0. The total is

$$(n-1) + (n-2) + \dots + 1 + 0 = \frac{n(n-1)}{2}.$$

That is $\frac{1}{2}n^2 - \frac{1}{2}n$, so $\Theta(n^2)$ in the worst case (no duplicates, so it never returns early). Nested loops that each run up to $n$ times usually mean $n^2$, even when the inner one starts partway along.

**A loop that doubles.** Not every loop counts by one:

```java
public static int countDoublings(int limit) {
    int steps = 0;

    for (int value = 1; value < limit; value *= 2) {
        steps++;
    }

    return steps;
}
```

`value` goes 1, 2, 4, 8, 16, ... and the loop stops once it reaches `limit`. That takes about $\log_2 n$ rounds, so $\Theta(\log n)$. The next section explains why.

> **Try it:** What is the worst-case running time of this method? Count how many times `count++` runs as a formula in $n$ first, then simplify.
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

## Logarithms come from halving

A **logarithm** answers the question: how many times can you halve something before it is down to 1? That count is $\log_2 n$.

Start with 16 and halve: 16, 8, 4, 2, 1. That is 4 halvings, and $\log_2 16 = 4$ because $2^4 = 16$. A million halves to 1 in about 20 steps, because $2^{20} = 1{,}048{,}576$. A billion takes about 30.

Think of a tournament bracket. 64 teams play down to 1 champion in 6 rounds, because each round halves the field and $2^6 = 64$. Doubling the number of teams adds only one more round.

That is what makes $O(\log n)$ so good: doubling the input adds one step.

Why do we write $O(\log n)$ with no base? Because logs in different bases differ only by a constant factor:

$$\log_2 n = \frac{\log_{10} n}{\log_{10} 2} \approx 3.32 \cdot \log_{10} n.$$

Big-O drops constant factors, so the base drops out too. In this course, an unlabeled log means base 2.

> **Try it:** Write a Java method `halvingsToOne(int n)` that halves `n` with integer division (`n = n / 2`) until it is 1, and returns how many halvings it took. Run it for 16, 1,000 and 1,000,000. Compare with `Math.log(n) / Math.log(2)`.

## Binary search: the classic $O(\log n)$

If the array is **sorted**, you can do much better than linear search. Think about finding a name in a printed phone book. You open near the middle, see you landed on "M", and know your "D" name is in the first half. You never look at the second half again.

**Binary search** does exactly that. It keeps a range `low` to `high` where the target must be, if it is there at all. Each round it checks the middle item and throws away the half that can't contain the target.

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

**A worked trace.** Search for 23 in `{4, 8, 15, 16, 23, 42, 50}` (indexes 0 to 6).

1. `low = 0`, `high = 6`, `middle = 3`. The value there is 16, which is less than 23, so `low = 4`.
2. `low = 4`, `high = 6`, `middle = 5`. The value is 42, more than 23, so `high = 4`.
3. `low = 4`, `high = 4`, `middle = 4`. The value is 23. Return 4.

Three rounds for seven items.

**The analysis.** Each round does a constant amount of work and at least halves the range. A range of $n$ items shrinks to empty after about $\log_2 n + 1$ rounds. So binary search is $\Theta(\log n)$ in the worst case. On a million sorted items, that is about 20 comparisons where linear search might need a million.

Two details worth noticing:

- `middle = low + (high - low) / 2` instead of `(low + high) / 2`. On huge arrays, `low + high` can overflow `int` and go negative. This version can't.
- The array **must be sorted**. On unsorted data binary search returns wrong answers without any error.

> **Try it:** Trace `binarySearch` on the same array for target 5, writing down `low`, `high` and `middle` each round. How many rounds run, and what does it return?

## Key terms

- **Model of computation (RAM model):** the simple picture of a computer where each basic step costs one unit of time.
- **Input size ($n$):** how big the input is, such as an array's length.
- **Worst case:** the most steps an algorithm takes on any input of size $n$.
- **Order of growth:** what a step count grows like once you drop constant factors and smaller terms.
- **Big-O, $O$:** an upper bound on growth, up to a constant factor, for large enough $n$.
- **Big-Omega, $\Omega$:** a lower bound on growth, in the same sense.
- **Big-Theta, $\Theta$:** a tight bound, both $O$ and $\Omega$.
- **Logarithm, $\log_2 n$:** how many times you can halve $n$ before reaching 1.
- **Binary search:** finding a target in a sorted array by halving the range each step, in $O(\log n)$ time.

## Going further

- Tim Roughgarden, *Algorithms Illuminated, Part 1*, Chapter 1 (especially "Guiding principles for the analysis of algorithms") and Chapter 2, "Asymptotic Notation". Chapter 2 does more worked Big-O proofs like the one above.
- Stanford Algorithms (Roughgarden), Part 1, the "Asymptotic Analysis" lectures: the same ideas with live examples.
- Pat Morin, *Open Data Structures* (Java edition), Section 1.3, "Mathematical Background" (logarithms and asymptotic notation), and Sections 1.4 and 1.5 on the model of computation and on time and space complexity.
