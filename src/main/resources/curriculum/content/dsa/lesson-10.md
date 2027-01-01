## Most important first

A queue (lesson 3) serves whoever arrived first. Sometimes that's wrong. In a hospital emergency room, a person with a heart attack goes ahead of someone with a sprained wrist who got there an hour earlier. What matters is **priority**, not arrival time.

A **priority queue** is a collection where you can always take out the most important item next. Its main operations:

- `add(item)`: put an item in.
- `peek()`: look at the most important item.
- `poll()`: take the most important item out.

"Most important" is whatever you decide: the smallest number, the earliest due date, the highest severity. If smallest comes first, it's a **min** priority queue. If largest comes first, it's a **max** priority queue.

In CribTrack terms: a list of tools where you always want the one whose calibration is due soonest.

## Why not just sort?

You could keep a sorted list. Then `peek` and `poll` are easy: the front item. But every `add` has to slide the new item into its place, which is $O(n)$ (lesson 2).

You could keep an unsorted list. Then `add` is $O(1)$: drop it at the end. But finding the smallest means checking every item, $O(n)$.

A **heap** sits in between. It's only *partly* sorted, just enough to always know the smallest item, and that makes every operation fast:

| Structure | `add` | `peek` | `poll` |
|---|---|---|---|
| Unsorted list | $O(1)$ | $O(n)$ | $O(n)$ |
| Sorted list | $O(n)$ | $O(1)$ | $O(1)$ at the right end |
| Binary heap | $O(\log n)$ | $O(1)$ | $O(\log n)$ |

## The heap rule

A **binary heap** is a binary tree (lesson 8) with two rules.

**Rule 1, the shape:** every level is full, except maybe the bottom one, which fills up from left to right with no gaps. A tree like that is called **complete**.

**Rule 2, the order (for a min-heap):** every parent is smaller than or equal to its children.

```text
            2
          /   \
         5     3
        / \   / \
       9   6 4   8
      /
     12
```

Check rule 2: 2 is smaller than 5 and 3; 5 is smaller than 9 and 6; 3 is smaller than 4 and 8; 9 is smaller than 12. Good.

Notice what the rule does **not** say. It says nothing about left versus right. 5 is on the left and 3 on the right, and that's fine. A heap is not a binary search tree. It only promises that every parent beats its children, which is enough to guarantee one thing: **the smallest item is always at the top.**

Think of a company where every manager is more senior than the people who report to them. The CEO is the most senior person, guaranteed. But you can't tell whether a director in sales is more senior than a director in engineering. You don't need to; you only ever need the top.

## Storing a heap in an array

Here's the clever part. Because the shape has no gaps, you don't need node objects at all. Read the tree row by row, left to right, and write the values into an array:

| Index | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| Value | 2 | 5 | 3 | 9 | 6 | 4 | 8 | 12 |

Now the family relationships are just arithmetic. For the node at index $i$:

$$\text{left child} = 2i + 1 \qquad \text{right child} = 2i + 2 \qquad \text{parent} = \left\lfloor \frac{i - 1}{2} \right\rfloor$$

(The $\lfloor \, \rfloor$ means round down, which is what Java's integer division does.)

Check it. The node 5 is at index 1. Its children are at $2 \times 1 + 1 = 3$ (value 9) and $2 \times 1 + 2 = 4$ (value 6). That matches the picture. The node 12 is at index 7; its parent is at $(7 - 1) / 2 = 3$, value 9. Right again.

No references, no `null` children, no wasted memory. The tree lives only in your head; the computer sees a plain array.

> **Try it:** For the array above, use the formulas to find the children of index 2 and the parent of index 6. Check each answer against the tree drawing.

## Adding: put it at the bottom, then bubble up

To add a value:

1. Put it in the next empty spot, the end of the array. That keeps the shape rule.
2. It might break the order rule, if it's smaller than its parent. So compare it with its parent, and if it's smaller, swap them.
3. Keep doing that until it's not smaller than its parent, or it reaches the top.

Step 3 is called **sift up** (or "bubble up"). Picture a new hire who's more senior than their manager getting swapped upward, one level at a time, until they sit under someone more senior.

**Trace: add 1** to the heap above.

| Step | Array | What happened |
|---|---|---|
| start | 2, 5, 3, 9, 6, 4, 8, 12 | |
| place at the end | 2, 5, 3, 9, 6, 4, 8, 12, **1** | index 8; parent is $(8-1)/2 = 3$, value 9 |
| 1 < 9: swap | 2, 5, 3, **1**, 6, 4, 8, 12, 9 | now at index 3; parent is index 1, value 5 |
| 1 < 5: swap | 2, **1**, 3, 5, 6, 4, 8, 12, 9 | now at index 1; parent is index 0, value 2 |
| 1 < 2: swap | **1**, 2, 3, 5, 6, 4, 8, 12, 9 | at the top: stop |

The 1 climbed one level per swap. A complete tree with $n$ items has about $\log_2 n$ levels (each level doubles), so sift up does at most $\log_2 n$ swaps: $O(\log n)$.

## Taking the smallest: swap in the last, then sift down

The smallest is at index 0, so `peek` just reads it: $O(1)$.

`poll` has to remove it and still leave a proper heap:

1. Save the top value to return.
2. Move the **last** item in the array up to the top, and shrink the array by one. The shape rule holds, because the gap is now at the end.
3. The new top is probably too big. Compare it with its **two children**, and swap it with the **smaller** child if that child is smaller than it.
4. Keep going down until it's not bigger than either child, or it's a leaf.

Step 3 is **sift down**. Why the smaller child? Because that child is about to become the parent of the other one, and it has to beat it.

**Trace: poll** from the heap `2, 5, 3, 9, 6, 4, 8, 12`.

| Step | Array | What happened |
|---|---|---|
| start | 2, 5, 3, 9, 6, 4, 8, 12 | return value will be 2 |
| move last to top | **12**, 5, 3, 9, 6, 4, 8 | children at 1 and 2: 5 and 3; smaller is 3 |
| 12 > 3: swap | 3, 5, **12**, 9, 6, 4, 8 | now at index 2; children at 5 and 6: 4 and 8; smaller is 4 |
| 12 > 4: swap | 3, 5, 4, 9, 6, **12**, 8 | index 5 has no children ($2 \times 5 + 1 = 11$ is past the end): stop |

Returned 2. The new smallest, 3, is at the top. Again one swap per level: $O(\log n)$.

> **Try it:** Start from `3, 5, 4, 9, 6, 12, 8` (the result above) and do two more polls on paper, writing a table like the one above for each. What values come out, and in what order? You've just done the start of **heap sort**: polling everything gives the values smallest to largest.

## Java's PriorityQueue

Java has a binary heap ready to use: `java.util.PriorityQueue`. By default it's a min-heap:

```java
PriorityQueue<Integer> readings = new PriorityQueue<>();

readings.add(42);
readings.add(7);
readings.add(19);

int smallest = readings.peek();
int removed = readings.poll();
```

`smallest` is 7, and `poll()` removes and returns that 7. Next in line is 19.

For your own objects, give it a comparator (lesson 7), which says what "smaller" means:

```java
record Tool(String name, LocalDate calibrationDue) {
}

PriorityQueue<Tool> dueSoonest = new PriorityQueue<>(Comparator.comparing(Tool::calibrationDue));
```

For a max-heap, reverse the comparator:

```java
PriorityQueue<Integer> biggestFirst = new PriorityQueue<>(Comparator.reverseOrder());
```

Things to know:

- `add` and `poll` are $O(\log n)$. `peek` is $O(1)$.
- Looping over a `PriorityQueue` with a `for` loop does **not** give sorted order. You get the array in heap order, like `2, 5, 3, 9, ...`. Only repeated `poll` gives sorted order.
- `contains` and `remove(item)` for an item in the middle are $O(n)$: the heap has no fast way to find it.

## Top-k: keep a small heap

A whole family of interview problems asks for **the k biggest** (or smallest, or most frequent, or closest) out of $n$ items. "The 3 tools with the most checkouts." "The 10 largest files."

The obvious way: sort everything and take the top k. That's $O(n \log n)$.

The heap way is smarter. To find the **k largest**, keep a **min-heap of size k**. It holds the best k seen so far, and its top is the weakest of those k: the one to beat.

```java
public static List<Integer> largestK(int[] numbers, int k) {
    PriorityQueue<Integer> bestSoFar = new PriorityQueue<>();

    for (int number : numbers) {
        bestSoFar.add(number);

        if (bestSoFar.size() > k) {
            bestSoFar.poll();
        }
    }

    return new ArrayList<>(bestSoFar);
}
```

Every number goes in. Whenever the heap grows past k, the smallest is thrown out. What's left at the end is the k largest.

Think of a sports team with 3 roster spots. Each new player who shows up is compared with the *weakest* player on the roster. If the new player is better, the weakest one is cut. The team always has the best 3 so far.

**Trace:** `{5, 1, 9, 3, 7, 8}`, k = 3.

| Number | Heap after adding | Too big? Poll | Heap after |
|---|---|---|---|
| 5 | 5 | | 5 |
| 1 | 1, 5 | | 1, 5 |
| 9 | 1, 5, 9 | | 1, 5, 9 |
| 3 | 1, 3, 5, 9 | poll 1 | 3, 5, 9 |
| 7 | 3, 5, 7, 9 | poll 3 | 5, 7, 9 |
| 8 | 5, 7, 8, 9 | poll 5 | 7, 8, 9 |

(The heap column lists what's inside, sorted for easy reading; the real array is in heap order.) The answer: 7, 8, 9.

**The cost.** The heap never holds more than $k + 1$ items, so each `add` and `poll` is $O(\log k)$. Doing it for $n$ numbers costs $O(n \log k)$. When k is small, like 10 out of a million, $\log k$ is about 3, so this is close to $O(n)$ and far faster than sorting. It also only needs $O(k)$ memory, so it works on data too big to hold at once, like lines streaming from a log file.

**Why a min-heap for the largest?** It feels backward. But the question at each step is "is this new number better than my *worst* keeper?" and a min-heap puts the worst keeper on top, ready to compare and throw out.

> **Try it:** Change `largestK` to find the **k smallest** instead. Which kind of heap do you need now, and which line changes? Trace your version on `{5, 1, 9, 3, 7, 8}` with k = 2.

## More heap patterns

| Problem | Heap idea |
|---|---|
| The k most frequent words | count them with a map (lesson 5), then top-k on the counts |
| The k closest points to a spot | top-k smallest by distance |
| Merge k sorted lists into one | a min-heap holding the front item of each list; poll the smallest, then add the next item from the same list |
| The next task to run, by priority | a priority queue of tasks, exactly as in the ER |
| The median of a stream of numbers | two heaps: a max-heap for the smaller half and a min-heap for the larger half, kept the same size |

## Key terms

- **Priority queue:** a collection where you always take out the most important item next.
- **Binary heap:** a complete binary tree where every parent is smaller than (min-heap) or larger than (max-heap) its children.
- **Complete tree:** every level full except maybe the bottom, which fills left to right.
- **Sift up:** swapping a new item up past bigger parents until it fits.
- **Sift down:** swapping an item down past smaller children until it fits.
- **Min-heap / max-heap:** smallest on top, or largest on top.
- **Top-k:** finding the k best items; done with a heap of size k in $O(n \log k)$.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 10, "Heaps": Section 10.1, "BinaryHeap: An Implicit Binary Tree", uses the same array layout and index formulas.
- Tech Interview Handbook, the "Heap" page, with its list of top-k practice problems.
- NeetCode 150, the "Heap / Priority Queue" group: Kth Largest Element in a Stream, Last Stone Weight and K Closest Points to Origin.
