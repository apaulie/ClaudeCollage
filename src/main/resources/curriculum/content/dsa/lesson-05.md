## Finding things by name

So far, to find something in a list you either walk the list ($O(n)$) or keep it sorted and use binary search ($O(\log n)$). A **hash map** does better: on average it finds an item in $O(1)$, one step, no matter how many items it holds.

Think of the mail slots behind the front desk of a hotel. Each room has its own slot, and the clerk doesn't search through all the mail for room 214. They walk straight to slot 214. A hash map gives every **key** (like a room number) a slot, so you can jump straight to its **value** (the mail).

A hash map stores **key-value pairs**:

| Key | Value |
|---|---|
| `"torque-wrench-03"` | `"checked out to Dana"` |
| `"caliper-11"` | `"in the crib"` |
| `"micrometer-07"` | `"out for calibration"` |

You ask "what's the value for `caliper-11`?" and get the answer without looking at the other keys. Each key shows up at most once. Put a new value under a key that's already there and it replaces the old one.

## Java's HashMap

Before looking inside, here's how you use one:

```java
Map<String, String> toolStatus = new HashMap<>();

toolStatus.put("caliper-11", "in the crib");
toolStatus.put("micrometer-07", "out for calibration");

String status = toolStatus.get("caliper-11");
boolean known = toolStatus.containsKey("drill-02");

toolStatus.remove("micrometer-07");
```

| Method | What it does | Average cost |
|---|---|---|
| `put(key, value)` | add or replace the value for a key | $O(1)$ |
| `get(key)` | the value for a key, or `null` if it isn't there | $O(1)$ |
| `getOrDefault(key, fallback)` | the value, or `fallback` if it isn't there | $O(1)$ |
| `containsKey(key)` | is this key in the map? | $O(1)$ |
| `remove(key)` | take the key and its value out | $O(1)$ |

Compare `containsKey` on a map with `contains` on an `ArrayList`: the list walks every item, $O(n)$; the map jumps to one slot.

## Step 1: turn the key into a number

An array can jump to slot 214 in one step, because slots are numbered. So the trick is to turn any key, even a string, into a slot number.

A **hash function** does that. It takes a key and gives back a number, always the same number for the same key. In Java, every object has one: `hashCode()`.

```java
int code = "caliper-11".hashCode();
```

That number can be huge or negative, so the map squeezes it into the size of its array with the remainder:

```java
int slot = Math.floorMod(key.hashCode(), buckets.length);
```

`Math.floorMod` is the remainder that never goes negative, the same one from the circular queue in lesson 3.

Here's a toy example with a made-up hash: add up the letters' positions in the alphabet (a = 1, b = 2, ...), and use an array of 8 slots.

| Key | Letter sum | Sum mod 8 | Slot |
|---|---|---|---|
| `"cab"` | 3 + 1 + 2 = 6 | 6 | 6 |
| `"bad"` | 2 + 1 + 4 = 7 | 7 | 7 |
| `"dig"` | 4 + 9 + 7 = 20 | 4 | 4 |
| `"bag"` | 2 + 1 + 7 = 10 | 2 | 2 |

Four keys, four different slots. To look up `"dig"`, add its letters, take the remainder, and go straight to slot 4.

Each slot is called a **bucket**.

## Step 2: handle collisions

What about `"abc"`? Its letters add to 1 + 2 + 3 = 6, the same as `"cab"`. Two keys, one bucket. That's a **collision**, and it can't be avoided: there are endless possible keys and only so many buckets.

The usual fix is **chaining**: each bucket holds a small list of the pairs that landed there. Think of the hotel giving two rooms the same mail slot. The clerk goes to the slot, then flips through the two or three letters in it.

```text
bucket 0: (empty)
bucket 2: [bag]
bucket 4: [dig]
bucket 6: [cab] -> [abc]
bucket 7: [bad]
```

A lookup now has two parts:

1. Hash the key to find its bucket. One step.
2. Walk that bucket's short list, comparing keys with `equals`, until one matches.

```java
public V get(K key) {
    int slot = Math.floorMod(key.hashCode(), buckets.length);

    for (Entry<K, V> entry : buckets[slot]) {
        if (entry.key().equals(key)) {
            return entry.value();
        }
    }

    // null here means "no value for this key", the same as java.util.HashMap.
    return null;
}
```

If the buckets stay short, say one or two entries each, step 2 is quick and the whole lookup is $O(1)$.

> **Try it:** Using the toy letter-sum hash with 8 buckets, find the bucket for `"ace"`, `"fig"` and `"bed"`. Draw the bucket table with all seven keys from this lesson. Which bucket is the most crowded?

## Step 3: keep the buckets short

If you keep adding keys to 8 buckets, the lists get long and lookups slow down. So the map watches its **load factor**:

$$\text{load factor} = \frac{\text{number of keys}}{\text{number of buckets}}$$

Java's `HashMap` starts with 16 buckets, and when the load factor passes 0.75, it doubles the bucket array and moves every key to its new bucket (the remainder changes when the array size changes). That's called **rehashing**.

This is the same idea as the growing array in lesson 2. One `put` that triggers a rehash costs $O(n)$, but it happens rarely and the work spreads out over all the puts before it. So `put` is **amortized** $O(1)$.

| Keys | Buckets | Load factor | What happens |
|---|---|---|---|
| 12 | 16 | 0.75 | fine |
| 13 | 16 | 0.81 | too full: grow to 32 and rehash |
| 13 | 32 | 0.41 | fine again |

## Average $O(1)$, worst $O(n)$

Notice the word "average" in the table of methods. A hash map is only fast if the hash function spreads keys out well.

Imagine a terrible hash function that returns 7 for every key. Every key lands in bucket 7, one long chain, and every lookup walks it. That's a plain linked list with extra steps: $O(n)$.

| Hash function | Buckets used | Lookup |
|---|---|---|
| spreads keys evenly | most of them, 1 or 2 keys each | $O(1)$ on average |
| returns the same number for everything | one, holding all $n$ keys | $O(n)$ |

Java's built-in types, like `String` and `Integer`, have good hash functions, so in practice lookups are $O(1)$. (Modern Java also turns a very long chain into a small tree, so even the bad case becomes $O(\log n)$.) In an interview, say "$O(1)$ on average" and you're right.

## equals and hashCode go together

When you use your own class as a key, Java needs to know when two keys are "the same." Two methods decide that:

- `equals` says whether two objects count as equal.
- `hashCode` picks the bucket.

The rule: **if two objects are equal, they must have the same hash code.** Otherwise the map hashes your lookup key to a different bucket than the stored one, never compares them, and says the key isn't there.

The easy way to get both right is a **record**, which writes `equals` and `hashCode` for you from its fields:

```java
public record ToolId(String shop, int number) {
}
```

```java
Map<ToolId, String> location = new HashMap<>();
location.put(new ToolId("east", 11), "shelf B");

String shelf = location.get(new ToolId("east", 11));
```

The second `ToolId` is a different object, but it has the same fields, so it's equal and hashes the same. `shelf` is `"shelf B"`.

With a plain class that doesn't override `equals` and `hashCode`, two objects are only equal if they're the *same object*, so that `get` would return `null`.

One more rule: **don't change a key after you put it in.** If a key's fields change, its hash code changes, and the map looks in the wrong bucket. Records help here too, since their fields can't change.

## Sets

A **set** is a hash map with keys and no values. It answers one question fast: "have I seen this before?"

```java
Set<String> seenSerials = new HashSet<>();

boolean wasNew = seenSerials.add("SN-4471");
boolean again = seenSerials.add("SN-4471");
boolean present = seenSerials.contains("SN-4471");
```

`wasNew` is `true`, `again` is `false` (it was already there, so nothing changed), and `present` is `true`. `add`, `contains` and `remove` are all $O(1)$ on average.

A set is the standard fix for "check if a value appears twice." Lesson 1's `hasDuplicate` compared every pair, $O(n^2)$. With a set, it's one pass:

```java
public static boolean hasDuplicate(int[] numbers) {
    Set<Integer> seen = new HashSet<>();

    for (int number : numbers) {
        boolean firstTime = seen.add(number);

        if (!firstTime) {
            return true;
        }
    }

    return false;
}
```

| $n$ | Pairs compared (lesson 1) | Set lookups (this version) |
|---|---|---|
| 10 | 45 | 10 |
| 1,000 | 499,500 | 1,000 |
| 1,000,000 | about 500,000,000,000 | 1,000,000 |

The trade: the set uses extra memory, $O(n)$, to save time. Trading memory for speed is one of the most common moves in interviews.

## Interview pattern: counting

Many problems start with "how many times does each thing appear?" That's a map from thing to count.

```java
public static Map<Character, Integer> countLetters(String word) {
    Map<Character, Integer> counts = new HashMap<>();

    for (char letter : word.toCharArray()) {
        counts.merge(letter, 1, Integer::sum);
    }

    return counts;
}
```

`merge(letter, 1, Integer::sum)` means: if `letter` isn't in the map, put 1; if it is, add 1 to what's there. For `"level"` the map ends up as `l=2, e=2, v=1`.

**Anagrams** (words with the same letters, like "listen" and "silent") are two words with equal letter counts: `countLetters(first).equals(countLetters(second))`. That's $O(n)$, where sorting both words would be $O(n \log n)$.

> **Try it:** Trace `countLetters("banana")` by hand. Write the map after each letter. Then say what `countLetters("banana").equals(countLetters("nabana"))` returns, and why.

## Interview pattern: look up what you need

The most famous interview problem, **two sum**: given an array and a target, find two positions whose numbers add up to the target.

The slow way tries every pair, $O(n^2)$. The fast way walks the array once, and for each number asks: "the number I'd need to pair with this one is `target - number`. Have I already seen it?" A map from number to its index answers that in one step.

```java
public static int[] twoSum(int[] numbers, int target) {
    Map<Integer, Integer> indexOfValue = new HashMap<>();

    for (int index = 0; index < numbers.length; index++) {
        int needed = target - numbers[index];

        if (indexOfValue.containsKey(needed)) {
            return new int[] {indexOfValue.get(needed), index};
        }

        indexOfValue.put(numbers[index], index);
    }

    return new int[0];
}
```

**Worked trace:** `numbers = {3, 8, 11, 5}`, `target = 13`.

| `index` | Number | Needed | In the map? | Map afterward |
|---|---|---|---|---|
| 0 | 3 | 10 | no | {3=0} |
| 1 | 8 | 5 | no | {3=0, 8=1} |
| 2 | 11 | 2 | no | {3=0, 8=1, 11=2} |
| 3 | 5 | 8 | yes, at 1 | return [1, 3] |

One pass, $O(n)$ time, $O(n)$ extra memory.

> **Try it:** Trace `twoSum(new int[] {2, 7, 4, 9}, 11)` with a table like the one above. What does it return? Why does the code check the map *before* putting the current number in? (Hint: try target 6 with the array `{3, 1}`.)

## Order, and the other maps

A `HashMap` does **not** keep keys in any order you can count on. Loop over it and the keys come out in bucket order, which looks random and can change when the map grows. If order matters, Java has two other maps:

| Map | Order when you loop | Cost of get and put |
|---|---|---|
| `HashMap` | none you can rely on | $O(1)$ average |
| `LinkedHashMap` | the order keys were first put in | $O(1)$ average |
| `TreeMap` | sorted by key | $O(\log n)$ |

`TreeMap` is built on a balanced search tree, which you'll meet in lesson 8.

## Key terms

- **Hash map:** a structure that stores key-value pairs and finds a key in $O(1)$ on average.
- **Key / value:** the name you look something up by, and what's stored under it.
- **Hash function (`hashCode`):** turns a key into a number, always the same one for the same key.
- **Bucket:** one slot of the map's array, holding the entries whose keys hashed there.
- **Collision:** two keys landing in the same bucket.
- **Chaining:** keeping a short list in each bucket to handle collisions.
- **Load factor:** keys divided by buckets; the map grows and rehashes when it gets too high.
- **Set:** a collection of unique keys with no values, for fast "have I seen this?" checks.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 5, "Hash Tables": Section 5.1, "ChainedHashTable", builds the chained table described here, and Section 5.3, "Hash Codes", covers what makes a good hash code.
- Tech Interview Handbook, the "Hash table" page: the common patterns and the problems to practice them on.
- NeetCode 150, the "Arrays & Hashing" group: Contains Duplicate, Valid Anagram and Two Sum are this lesson's three patterns.
