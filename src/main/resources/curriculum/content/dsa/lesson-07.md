## A method that calls itself

**Recursion** is when a method solves a problem by calling itself on a smaller piece of the same problem.

Think of a line of people at a concert, and you want to know what row you're in. You can't see the front. So you ask the person in front of you, "what row are you in?" They don't know either, so they ask the person in front of *them*. This goes on until it reaches someone in row 1, who just knows. Then the answers come back: "1", "2", "3"... each person adds one and passes it back.

Every recursive method has two parts:

- A **base case**: a version small enough to answer directly, with no more calls. (The person in row 1.)
- A **recursive case**: answer by calling yourself on something smaller, then use that answer. (Ask the person in front, add one.)

```java
public static int rowNumber(int peopleInFront) {
    if (peopleInFront == 0) {
        return 1;
    }

    int rowAhead = rowNumber(peopleInFront - 1);

    return rowAhead + 1;
}
```

Forget the base case and the calls never stop. Each call waits on the next one, the waiting calls pile up, and Java throws a `StackOverflowError`.

## The call stack, drawn out

Lesson 3 said that each method call gets a **stack frame** pushed onto the **call stack**. Recursion is where that picture earns its keep.

Here's a classic: the sum of the numbers from 1 to $n$.

```java
public static int sumUpTo(int n) {
    if (n == 0) {
        return 0;
    }

    int restOfSum = sumUpTo(n - 1);

    return n + restOfSum;
}
```

Watch `sumUpTo(3)`. Going down, each call waits for the one below it:

| Stack (top is newest) | What's happening |
|---|---|
| `sumUpTo(3)` | needs `sumUpTo(2)`, waits |
| `sumUpTo(3)`, `sumUpTo(2)` | needs `sumUpTo(1)`, waits |
| `sumUpTo(3)`, `sumUpTo(2)`, `sumUpTo(1)` | needs `sumUpTo(0)`, waits |
| ... `sumUpTo(0)` | base case: returns 0 |

Coming back up, each waiting call finishes:

| Call | Gets back | Returns |
|---|---|---|
| `sumUpTo(1)` | 0 | 1 + 0 = 1 |
| `sumUpTo(2)` | 1 | 2 + 1 = 3 |
| `sumUpTo(3)` | 3 | 3 + 3 = 6 |

Two things to notice:

- At the deepest point there were 4 frames on the stack. The stack's depth is memory: recursion $n$ levels deep uses $O(n)$ memory, even though there's no array in sight.
- Java's stack fits a few thousand frames before it overflows. So `sumUpTo(100000)` crashes, while a plain loop would be fine. Recursion is best when the depth stays small, like $\log n$.

> **Try it:** Write a recursive method `countDigits(int number)` that returns how many digits a positive number has. The base case is a number under 10. Trace `countDigits(4071)` with a stack table like the one above.

## Writing a recursive method

A recipe that works almost every time:

1. **What's the smallest input?** Answer it directly. That's the base case.
2. **Pretend the method already works on anything smaller.** This is the key leap. Don't trace all the way down in your head; trust that `sumUpTo(n - 1)` gives the right answer.
3. **Use that answer to build the answer for the full input.**
4. **Check the input really gets smaller every call**, so it must hit the base case.

This "trust the smaller call" step feels strange at first. It's the same thing as the concert line: each person doesn't know how the people ahead figure it out. They just trust the answer they get back and add one.

## Sorting slowly: insertion sort

**Sorting** means putting items in order. It's worth knowing two or three ways to do it, because the ideas show up everywhere.

**Insertion sort** is how most people sort a hand of cards. Pick up one card at a time and slide it left into its place among the cards you already hold.

```java
public static void insertionSort(int[] numbers) {
    for (int next = 1; next < numbers.length; next++) {
        int value = numbers[next];
        int position = next;

        while (position > 0 && numbers[position - 1] > value) {
            numbers[position] = numbers[position - 1];
            position--;
        }

        numbers[position] = value;
    }
}
```

Trace it on `{5, 2, 4, 1}`:

| Step | Picked up | Sorted part | Still to sort |
|---|---|---|---|
| start | | 5 | 2, 4, 1 |
| 1 | 2 | 2, 5 | 4, 1 |
| 2 | 4 | 2, 4, 5 | 1 |
| 3 | 1 | 1, 2, 4, 5 | |

On a reversed array, every new card slides all the way left: $1 + 2 + \dots + (n-1)$ moves, about $n^2/2$. So insertion sort is $O(n^2)$. But on an array that's *almost* sorted, each card slides only a step or two, and it's nearly $O(n)$. That's why real sorting libraries use it for small or nearly sorted pieces.

## Sorting fast: merge sort

**Merge sort** uses recursion and a strategy called **divide and conquer**: split the problem in half, solve each half, then combine the answers.

1. Split the array into a left half and a right half.
2. Sort each half (by calling merge sort on it: recursion).
3. **Merge** the two sorted halves into one sorted array.

The base case: an array of 0 or 1 items is already sorted.

Merging is the clever part. Two sorted piles of papers, smallest on top. Look at the top paper of each pile, take the smaller one, and put it on the output pile. Repeat until both piles are empty.

```java
private static int[] merge(int[] left, int[] right) {
    int[] merged = new int[left.length + right.length];
    int leftIndex = 0;
    int rightIndex = 0;

    for (int outIndex = 0; outIndex < merged.length; outIndex++) {
        boolean takeLeft = rightIndex == right.length
                || (leftIndex < left.length && left[leftIndex] <= right[rightIndex]);

        if (takeLeft) {
            merged[outIndex] = left[leftIndex];
            leftIndex++;
        } else {
            merged[outIndex] = right[rightIndex];
            rightIndex++;
        }
    }

    return merged;
}
```

Merge `{2, 5, 8}` and `{1, 6}`:

| Left top | Right top | Take | Output so far |
|---|---|---|---|
| 2 | 1 | 1 | 1 |
| 2 | 6 | 2 | 1, 2 |
| 5 | 6 | 5 | 1, 2, 5 |
| 8 | 6 | 6 | 1, 2, 5, 6 |
| 8 | (empty) | 8 | 1, 2, 5, 6, 8 |

Every step places one item, so merging $n$ items is $O(n)$.

Here's the whole split-and-merge on `{6, 3, 8, 1}`, drawn as levels:

```text
split:   [6 3 8 1]
         [6 3]   [8 1]
         [6] [3] [8] [1]      <- base cases
merge:   [3 6]   [1 8]
         [1 3 6 8]
```

**Why it's $O(n \log n)$.** Look at the picture level by level. Each level of merging touches all $n$ items once, so each level costs $O(n)$. How many levels? You halve the array until pieces have 1 item, which takes $\log_2 n$ halvings (lesson 1). So:

| Array size $n$ | Levels ($\log_2 n$) | Work per level | Total |
|---|---|---|---|
| 8 | 3 | 8 | 24 |
| 1,024 | 10 | 1,024 | about 10,000 |
| 1,000,000 | 20 | 1,000,000 | about 20,000,000 |

$n$ work on each of $\log n$ levels is $O(n \log n)$. Compare a million items: 20 million steps for merge sort against about 500 billion for insertion sort's worst case.

The cost: merge sort makes new arrays while merging, so it uses $O(n)$ extra memory.

> **Try it:** On paper, draw the split-and-merge levels for `{7, 2, 9, 4, 3, 8}`, like the picture above. Then write out the merge of the last two halves as a table.

## Quicksort, in one idea

You'll hear about **quicksort** too. It's also divide and conquer, but it does the hard work *before* the recursion instead of after:

1. Pick one item, the **pivot**.
2. Rearrange so everything smaller than the pivot is on its left and everything bigger is on its right. The pivot is now in its final spot.
3. Quicksort the left part and the right part.

On average it's $O(n \log n)$ and very fast in practice, with no extra array. But if the pivot is always the smallest or biggest item (say, always picking the first item of an already-sorted array), each split peels off only one item, and it slides to $O(n^2)$. Picking the pivot at random makes that very unlikely.

| Sort | Average | Worst | Extra memory | Keeps equal items in order? |
|---|---|---|---|---|
| Insertion | $O(n^2)$ | $O(n^2)$ | $O(1)$ | yes |
| Merge | $O(n \log n)$ | $O(n \log n)$ | $O(n)$ | yes |
| Quick | $O(n \log n)$ | $O(n^2)$ | $O(\log n)$ for the recursion | no |

The last column is called **stability**. A **stable** sort keeps items that compare equal in the order they started. Sort a list of tools by due date, and a stable sort keeps tools due the same day in their original order.

## Sorting in real Java code

In real code you almost never write your own sort. Java's are well tested and fast:

```java
int[] readings = {42, 7, 19, 3};
Arrays.sort(readings);

List<String> toolNames = new ArrayList<>(List.of("wrench", "caliper", "anvil"));
Collections.sort(toolNames);
```

To sort your own objects, hand the sort a **comparator**: a rule for which of two items comes first.

```java
record Tool(String name, LocalDate calibrationDue) {
}

List<Tool> tools = new ArrayList<>(loadTools());
tools.sort(Comparator.comparing(Tool::calibrationDue));
```

`Comparator.comparing(Tool::calibrationDue)` means "compare tools by their due date." Add `.thenComparing(Tool::name)` to break ties by name, or `.reversed()` to flip the order.

Sorting objects in Java is stable and $O(n \log n)$. In an interview, "I'd sort first, that's $O(n \log n)$" is a perfectly good opening move. Sorting often unlocks binary search or two pointers.

## Binary search, one step further

Lesson 1 used binary search to find a value. The more useful version finds a **boundary**: the first position where something becomes true.

Say you have a sorted array with repeats, `{2, 4, 4, 4, 7, 9}`, and you want the *first* 4. Plain binary search might land on any of the three. Instead, ask at each middle: "is this value at least 4?" The answers look like this:

| Index | 0 | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|---|
| Value | 2 | 4 | 4 | 4 | 7 | 9 |
| At least 4? | no | yes | yes | yes | yes | yes |

It's a row of "no" followed by a row of "yes". Binary search can find where the switch happens:

```java
public static int firstAtLeast(int[] sortedNumbers, int target) {
    int low = 0;
    int high = sortedNumbers.length;

    while (low < high) {
        int middle = low + (high - low) / 2;

        if (sortedNumbers[middle] >= target) {
            high = middle;
        } else {
            low = middle + 1;
        }
    }

    return low;
}
```

When the middle says "yes", the first yes is at the middle or to its left, so keep the middle (`high = middle`). When it says "no", the first yes is to the right (`low = middle + 1`). The range shrinks until `low` and `high` meet on the first yes. If every answer is "no", it returns the array's length.

| Round | `low` | `high` | `middle` | Value | At least 4? |
|---|---|---|---|---|---|
| 1 | 0 | 6 | 3 | 4 | yes: `high = 3` |
| 2 | 0 | 3 | 1 | 4 | yes: `high = 1` |
| 3 | 0 | 1 | 0 | 2 | no: `low = 1` |
| end | 1 | 1 | | | return 1 |

This no-then-yes shape shows up in lots of problems that don't look like searching at all, like "what's the smallest batch size that finishes the job in time?" If you can answer yes or no for any guess, and the answers flip only once, binary search finds the flip in $O(\log n)$ guesses.

> **Try it:** Trace `firstAtLeast` on `{1, 3, 3, 5, 8}` for target 6. What does it return? Then use it twice to count how many 4s are in `{2, 4, 4, 4, 7, 9}`. (Hint: the first position at least 4, and the first position at least 5.)

## Key terms

- **Recursion:** a method solving a problem by calling itself on a smaller version of it.
- **Base case:** the smallest input, answered directly with no more calls.
- **Recursive case:** the part that calls itself on something smaller and builds on the answer.
- **Call stack depth:** how many calls are waiting at once; it costs memory.
- **Divide and conquer:** split the problem, solve the pieces, combine the answers.
- **Merge:** combining two sorted lists into one sorted list in $O(n)$.
- **Pivot:** the item quicksort splits the others around.
- **Stable sort:** a sort that keeps equal items in their starting order.
- **Comparator:** a rule that says which of two items comes first.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 11, "Sorting Algorithms": Section 11.1, "Comparison-Based Sorting", covers merge sort and quicksort with the same level-by-level argument.
- Tech Interview Handbook, the "Recursion", "Sorting and searching" and "Binary search" pages.
- NeetCode 150, the "Binary Search" group: Binary Search, Search a 2D Matrix and Koko Eating Bananas, the last one a "search for the flip point" problem.
