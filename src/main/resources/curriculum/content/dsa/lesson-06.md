## Strings are arrays of characters

A `String` in Java is a row of characters, numbered from 0, just like an array:

| Index | 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| `"crib!"` | c | r | i | b | ! |

`text.charAt(2)` is `'i'`, and `text.length()` is 5. Reading one character is $O(1)$, for the same reason reading `array[2]` is: the computer jumps straight to the slot.

So everything from the array lessons carries over. This lesson adds two tricks that solve a huge share of string and array interview problems: **two pointers** and the **sliding window**. Both turn an $O(n^2)$ "try every pair" answer into an $O(n)$ single pass.

## Strings can't change

One big difference from arrays: a Java `String` is **immutable**. Once made, it never changes. Methods that look like they change it, such as `toUpperCase()` or `replace()`, actually build a brand new string and leave the old one alone.

That matters for Big-O. Look at this loop:

```java
String report = "";

for (String line : lines) {
    report = report + line + "\n";
}
```

Each `+` copies the whole report so far into a new string. The copies get longer every time:

| Line added | Characters copied (10-character lines) |
|---|---|
| 1 | 11 |
| 2 | 22 |
| 3 | 33 |
| ... | ... |
| 1,000 | 11,000 |

That adds up to about 5.5 million characters copied for 1,000 lines: $O(n^2)$.

The fix is `StringBuilder`, a growable array of characters, like the array-backed list from lesson 2. Adding to the end is amortized $O(1)$:

```java
StringBuilder report = new StringBuilder();

for (String line : lines) {
    report.append(line);
    report.append('\n');
}

String finished = report.toString();
```

Same result, $O(n)$ total.

A few more string facts worth knowing:

- Compare strings with `equals`, never `==`. `==` checks whether they're the same object in memory, not whether they hold the same letters.
- `text.toCharArray()` gives you a `char[]` you *can* change, which helps when a problem wants you to rearrange letters.
- `Character.isLetterOrDigit(symbol)` and `Character.toLowerCase(symbol)` handle most "ignore punctuation and case" rules.

> **Try it:** Write a loop that builds the string `"0,1,2,...,9999"` once with `+` and once with `StringBuilder`. Time both with `System.nanoTime()`. Then double the count to 20,000. Which version's time roughly doubled, and which roughly went up 4 times?

## Two pointers from both ends

Here's the first trick. Put one finger at the start of the array and one at the end, and walk them toward each other.

Think of two people checking a row of lockers, one starting at each end. They meet in the middle, and together they've looked at every locker exactly once.

**Example: is it a palindrome?** A **palindrome** reads the same forward and backward, like "level" or "racecar". Compare the first and last characters, then the second and second-to-last, and so on.

```java
public static boolean isPalindrome(String text) {
    int left = 0;
    int right = text.length() - 1;

    while (left < right) {
        if (text.charAt(left) != text.charAt(right)) {
            return false;
        }

        left++;
        right--;
    }

    return true;
}
```

Trace it on `"racecar"` (indexes 0 to 6):

| `left` | `right` | Characters | Match? |
|---|---|---|---|
| 0 | 6 | r, r | yes |
| 1 | 5 | a, a | yes |
| 2 | 4 | c, c | yes |
| 3 | 3 | stop: `left` is no longer less than `right` | |

Three comparisons for 7 characters. Each character is looked at once at most, so it's $O(n)$ time and $O(1)$ extra memory: just two index variables.

> **Try it:** Change `isPalindrome` so it ignores anything that isn't a letter or digit, and ignores case, so `"A man, a plan, a canal: Panama"` counts. Hint: inside the loop, move `left` forward while it's on a symbol you're skipping, and the same for `right` going backward. Keep the `left < right` check in those inner loops.

## Two pointers on a sorted array

The second version needs a **sorted** array. Problem: find two numbers that add up to a target.

Lesson 5 solved this with a hash map. If the array is already sorted, two pointers solve it with no extra memory at all.

Start with `left` at the smallest number and `right` at the biggest. Add them:

- Too small? The only way to get bigger is to move `left` up to a bigger number.
- Too big? Move `right` down to a smaller number.
- Just right? Done.

```java
public static int[] pairWithSum(int[] sortedNumbers, int target) {
    int left = 0;
    int right = sortedNumbers.length - 1;

    while (left < right) {
        int pairSum = sortedNumbers[left] + sortedNumbers[right];

        if (pairSum == target) {
            return new int[] {left, right};
        }

        if (pairSum < target) {
            left++;
        } else {
            right--;
        }
    }

    return new int[0];
}
```

Trace it on `{1, 3, 4, 6, 8, 11}` with target 10:

| `left` | `right` | Numbers | Sum | Move |
|---|---|---|---|---|
| 0 | 5 | 1 + 11 | 12 | too big: `right--` |
| 0 | 4 | 1 + 8 | 9 | too small: `left++` |
| 1 | 4 | 3 + 8 | 11 | too big: `right--` |
| 1 | 3 | 3 + 6 | 9 | too small: `left++` |
| 2 | 3 | 4 + 6 | 10 | found: return [2, 3] |

**Why it never skips the answer.** When the sum is too big with `right` at 11, then 11 plus *anything* at `left` or beyond is too big too, because everything from `left` on is at least as big as `sortedNumbers[left]`. So 11 can't be in the answer, and throwing it out is safe. The same reasoning works for `left` when the sum is too small. Each step rules out one number, so after at most $n$ steps you've either found the pair or ruled everything out: $O(n)$.

| Method | Time | Extra memory | Needs sorted input? |
|---|---|---|---|
| Try every pair | $O(n^2)$ | $O(1)$ | no |
| Hash map (lesson 5) | $O(n)$ | $O(n)$ | no |
| Two pointers | $O(n)$ | $O(1)$ | yes |

## Fast and slow pointers

A third kind: both pointers start at the front, but one moves faster.

**Example: remove duplicates from a sorted array, in place.** `slow` marks where the next unique value should go. `fast` walks every item. When `fast` finds a value different from the last one kept, copy it down to `slow`.

```java
public static int removeDuplicates(int[] sortedNumbers) {
    if (sortedNumbers.length == 0) {
        return 0;
    }

    int slow = 1;

    for (int fast = 1; fast < sortedNumbers.length; fast++) {
        if (sortedNumbers[fast] != sortedNumbers[slow - 1]) {
            sortedNumbers[slow] = sortedNumbers[fast];
            slow++;
        }
    }

    return slow;
}
```

It returns how many unique values there are, and they now fill the front of the array. On `{2, 2, 3, 5, 5, 5, 8}` the front becomes `2, 3, 5, 8` and it returns 4. One pass, $O(n)$, no extra array.

Think of a librarian shelving returned books. One hand pulls from the cart (fast), the other places books on the shelf (slow), skipping copies the shelf already has.

> **Try it:** Trace `removeDuplicates` on `{1, 1, 1, 2, 3, 3}`. Make a table with columns `fast`, `sortedNumbers[fast]`, `sortedNumbers[slow - 1]`, "copy?" and `slow`. What does it return, and what do the first few slots of the array hold?

## The sliding window

The second big trick is for problems about a **run of items next to each other**: "the longest stretch where...", "the best 7 days in a row...". A run of neighbors is called a **substring** (in a string) or a **subarray** (in an array).

Picture a window frame you slide along a row of items. You only ever look at what's inside the frame. To move it one step right, one item comes in on the right and one leaves on the left. You don't recount the whole window; you just adjust for the two that changed.

**Fixed-size window example:** the highest total of any 3 days in a row, from daily tool checkouts.

```java
public static int bestThreeDays(int[] dailyCheckouts) {
    int windowTotal = 0;

    for (int day = 0; day < 3; day++) {
        windowTotal += dailyCheckouts[day];
    }

    int bestTotal = windowTotal;

    for (int day = 3; day < dailyCheckouts.length; day++) {
        windowTotal += dailyCheckouts[day];
        windowTotal -= dailyCheckouts[day - 3];
        bestTotal = Math.max(bestTotal, windowTotal);
    }

    return bestTotal;
}
```

(It assumes at least 3 days of data.) Trace it on `{4, 2, 7, 1, 8, 3}`:

| Window (days) | Comes in | Leaves | Window total | Best so far |
|---|---|---|---|---|
| 0 to 2 | | | 4 + 2 + 7 = 13 | 13 |
| 1 to 3 | 1 | 4 | 13 + 1 - 4 = 10 | 13 |
| 2 to 4 | 8 | 2 | 10 + 8 - 2 = 16 | 16 |
| 3 to 5 | 3 | 7 | 16 + 3 - 7 = 12 | 16 |

Adding up every window from scratch would cost $O(n \times k)$ for a window of size $k$. Sliding costs $O(n)$: two small changes per step.

## A window that grows and shrinks

Harder problems let the window change size. The classic: **the longest substring with no repeated characters.**

The window is the stretch from `start` to `end`. Keep pushing `end` right to grow it. If the new character is already in the window, the window is broken, so pull `start` right until the repeat is gone. A set (lesson 5) remembers what's inside the window.

```java
public static int longestWithoutRepeats(String text) {
    Set<Character> inWindow = new HashSet<>();
    int start = 0;
    int longest = 0;

    for (int end = 0; end < text.length(); end++) {
        char incoming = text.charAt(end);

        while (inWindow.contains(incoming)) {
            inWindow.remove(text.charAt(start));
            start++;
        }

        inWindow.add(incoming);
        longest = Math.max(longest, end - start + 1);
    }

    return longest;
}
```

Trace it on `"abcabd"`:

| `end` | Incoming | Repeat? | `start` after shrinking | Window | Length | Longest |
|---|---|---|---|---|---|---|
| 0 | a | no | 0 | a | 1 | 1 |
| 1 | b | no | 0 | ab | 2 | 2 |
| 2 | c | no | 0 | abc | 3 | 3 |
| 3 | a | yes | 1 | bca | 3 | 3 |
| 4 | b | yes | 2 | cab | 3 | 3 |
| 5 | d | no | 2 | cabd | 4 | 4 |

The answer is 4 (`"cabd"`).

**Why it's $O(n)$ even with a loop inside a loop.** The inner `while` looks scary, but count what it does over the whole run: `start` only ever moves right, and it can move at most $n$ times in total. `end` also moves at most $n$ times. So the total work is at most $2n$ steps: $O(n)$. Lesson 1's rule "nested loops usually mean $n^2$" has exceptions, and this is the classic one. Count the total moves, not the loops.

> **Try it:** Trace `longestWithoutRepeats("pwwkew")` with a table like the one above. What's the answer, and which substring is it?

## Spotting which trick to use

| The problem mentions... | Try |
|---|---|
| a sorted array and a pair that adds up to something | two pointers from both ends |
| reading the same forward and backward, or reversing in place | two pointers from both ends |
| removing or compacting items in place | fast and slow pointers |
| "in a row", "consecutive", "substring", "subarray", with a fixed length | fixed sliding window |
| "longest" or "shortest" stretch that follows some rule | growing and shrinking window |
| counting letters, anagrams | a count map (lesson 5) |

In an interview, say the brute-force idea first ("I could try every pair, that's $O(n^2)$"), then say which trick cuts it down and why. Interviewers want to hear that reasoning out loud.

## Key terms

- **Immutable:** can't be changed after it's made; Java strings are immutable.
- **`StringBuilder`:** a growable character array for building strings in $O(n)$ total.
- **Palindrome:** text that reads the same forward and backward.
- **Two pointers:** two indexes that move through the data, from both ends or at different speeds, so one pass does the job.
- **Substring / subarray:** a run of neighboring characters or items.
- **Sliding window:** a range of neighbors that moves along the data, adding the item coming in and removing the one going out.

## Going further

- Tech Interview Handbook, the "String", "Array" and "Sliding window" pages: the patterns here with more practice problems.
- NeetCode 150, the "Two Pointers" group (Valid Palindrome, Two Sum II) and the "Sliding Window" group (Longest Substring Without Repeating Characters, Best Time to Buy and Sell Stock).
- The Java documentation for `String` and `StringBuilder`, for the full list of methods.
