## Memory is a row of numbered boxes

Picture the wall of PO boxes at a post office. Every box is the same size, and every box has a number. If you know the number, you walk straight to it. You don't open boxes 1 through 499 to find box 500.

Computer memory works the same way. It is a long row of same-sized slots, each with a number called its **address**. The CPU can jump to any address in one step. That ability, reaching any slot directly, is what "random access" in **random-access memory** means.

## Arrays and why indexing is $O(1)$

An **array** is a run of boxes side by side, all holding the same type. When Java makes `new int[100]`, it reserves 100 slots in a row and remembers where the first one starts.

Because the slots are in a row and all the same size, the computer can work out where any item lives with one bit of arithmetic:

$$\text{address of } a[i] = \text{start} + i \times \text{size of one item}.$$

An `int` takes 4 bytes. If the array starts at address 1000, then `a[0]` is at 1000, `a[1]` at 1004, and `a[25]` at $1000 + 25 \times 4 = 1100$. One multiply, one add, one memory read. That is the same work whether the array has 10 items or 10 million, so reading or writing `a[i]` is $O(1)$: **constant time**.

This is also why array indexes start at 0. The index is the *offset* from the start: item 0 is zero steps from the beginning.

The catch: an array's length is fixed when you make it. `new int[100]` will always have exactly 100 slots. You can't squeeze in a 101st. Asking for `a[100]` throws an `ArrayIndexOutOfBoundsException`, because that slot was never reserved and may belong to something else.

> **Try it:** An array of `long` values (8 bytes each) starts at address 2000. On paper, work out the address of item 0, item 1 and item 50. Then explain in one sentence why finding item 50 takes no longer than finding item 1.

## The List idea: what, not how

Most programs need a sequence that can grow and shrink: a playlist, a to-do list, the lines of a file. You want to say "give me item 3" or "put this in at position 2" without caring how it is stored.

That wish list of operations is an **interface**: a contract that says *what* a structure can do, without saying *how*. Any class that keeps the promises is an **implementation**. A restaurant menu is the interface; the kitchen is the implementation. You order from the menu and don't need to know whether they use gas or electric.

Here is a small List interface, close to what Java's own `java.util.List` offers at its core:

```java
public interface SimpleList<T> {

    int size();

    T get(int index);

    T set(int index, T value);

    void add(int index, T value);

    T remove(int index);
}
```

- `get(index)` returns the item at that position.
- `set(index, value)` replaces it and returns the old one.
- `add(index, value)` inserts a new item there; everything after it moves back one position.
- `remove(index)` takes the item out and returns it; everything after moves up one.

Positions run from 0 to `size() - 1`. The rest of this lesson builds one implementation, backed by an array. The next two lessons build others. Same menu, different kitchens, different speeds.

## An array-backed list

The plan: keep an array that is usually a bit bigger than you need, plus a count of how many slots are actually in use. Slots 0 to `size - 1` hold the list. The rest are spare room.

Think of a row of theater seats. Your group sits together from the left end, and some empty seats are left on the right. The **capacity** is the number of seats in the row (`items.length`). The **size** is how many people are sitting.

```java
public class ArrayBackedList<T> implements SimpleList<T> {

    private Object[] items = new Object[1];
    private int size = 0;

    @Override
    public int size() {
        return size;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index, size);
        return (T) items[index];
    }

    @Override
    @SuppressWarnings("unchecked")
    public T set(int index, T value) {
        checkIndex(index, size);
        T oldValue = (T) items[index];
        items[index] = value;
        return oldValue;
    }

    private static void checkIndex(int index, int limit) {
        if (index < 0 || index >= limit) {
            throw new IndexOutOfBoundsException("index " + index + ", limit " + limit);
        }
    }

    // add, remove and resize come next.
}
```

A note on `Object[]`: Java won't let you write `new T[1]`, because generic types are erased at run time. So the array holds plain `Object`s, and `get` casts each one back to `T`. The `@SuppressWarnings("unchecked")` tells the compiler you know the cast is safe, which it is, since only `T` values ever go in.

`get` and `set` are one array access each: $O(1)$. That is the big win of an array-backed list.

## Adding and removing in the middle

To insert at position `index`, everyone from `index` onward has to scoot one seat to the right to open a gap. To remove, everyone after the gap scoots one seat left to close it.

```java
@Override
public void add(int index, T value) {
    checkIndex(index, size + 1);

    if (size == items.length) {
        resize();
    }

    for (int position = size; position > index; position--) {
        items[position] = items[position - 1];
    }

    items[index] = value;
    size++;
}

@Override
@SuppressWarnings("unchecked")
public T remove(int index) {
    checkIndex(index, size);
    T removedValue = (T) items[index];

    for (int position = index; position < size - 1; position++) {
        items[position] = items[position + 1];
    }

    // Clear the old last slot so the garbage collector can reclaim what it pointed to.
    items[size - 1] = null;
    size--;

    return removedValue;
}
```

Notice two details in `add`:

- `checkIndex(index, size + 1)` allows `index == size`, which means "add at the end." That is a legal insert even though there is no item there yet.
- The shifting loop runs from the **back** toward the front. If it ran front to back, it would copy item `index` over item `index + 1`, then copy that same value again, smearing one item down the whole list.

**The cost.** The loop moves every item after `index`, which is `size - index` moves. Adding at the end moves nothing: $O(1)$, apart from resizing. Adding at the front moves everything: $O(n)$. In general, `add` and `remove` at position $i$ cost $O(n - i)$.

> **Try it:** Start with a list holding `A, B, C` in an array of capacity 4. On paper, draw the four boxes after `add(1, "X")`, writing down the array after each pass of the shifting loop. Then draw it after `remove(0)`. What is `size` at each point?

## Growing: make a bigger array and copy

When the array is full, `add` calls `resize`. An array can't grow in place, so you make a new, bigger one and copy everything over. It is like moving your group to a longer row of seats.

```java
private void resize() {
    int newCapacity = Math.max(2 * size, 1);
    Object[] biggerItems = new Object[newCapacity];

    for (int position = 0; position < size; position++) {
        biggerItems[position] = items[position];
    }

    items = biggerItems;
}
```

The new array is **twice** as big. (The `Math.max` handles a list of size 0, so the capacity is never 0.) Copying $n$ items costs $O(n)$. So one unlucky `add` at the end costs $O(n)$, while most cost $O(1)$.

Is that a problem? Not really, and the next section shows why.

The same trick works in reverse. If you remove a lot of items, the array may end up mostly empty, wasting memory. A common rule, used in *Open Data Structures*, is: when the array is at least three times bigger than the list, resize it down to twice the list's size.

> **Try it:** Add shrinking to `remove`. After `size--`, check whether `items.length >= 3 * size`, and if so call `resize()`. Trace it: start with capacity 8 and 4 items, then remove items one at a time. At what sizes does the array shrink, and to what capacity?

## Amortized analysis: the bank account

Suppose you start with an empty list and call `add` at the end $n$ times. Most adds cost 1 step. Every so often one costs a lot, because it copies the whole array. What does a single add cost "on average" over the whole run?

Here is the bank-account way of seeing it. Every time you call `add`, you pay **3 coins**:

- 1 coin pays for putting the new item in its slot.
- 2 coins go into a savings account.

Now look at a resize. Say the array just grew to capacity $m$, half full with $m/2$ items. Before the next resize, you do $m/2$ more adds, each saving 2 coins. That's $m/2 \times 2 = m$ coins saved. When the array fills up at $m$ items, the copy costs $m$ steps. The savings cover it exactly.

So the account never goes negative. Every add pays a flat 3 coins, and that covers *all* the work, copying included. The total for $n$ adds is at most $3n$ steps, which is $O(n)$ in total and $O(1)$ per add. This is called **amortized** $O(1)$: an expensive operation's cost is spread across the cheap ones before it, like saving a little each month for a yearly bill.

You can also just add up the copies. If you start at capacity 1 and double, the copies happen at sizes 1, 2, 4, 8, and so on, up to $n$:

$$1 + 2 + 4 + \dots + n < 2n.$$

Each doubling copies about as many items as all the earlier ones put together. So the total copying is less than $2n$, plus $n$ steps to place the items.

**Amortized is not the same as average case.** Average case is about likely inputs and needs an assumption about them. Amortized is a guarantee: *any* sequence of $n$ adds costs $O(n)$ in total, with no luck involved. One single add can still be slow, which matters in rare places like real-time audio code.

## Why double and not add one more slot?

It is tempting to grow by exactly what you need: when full, make an array one slot bigger. That saves memory. It is also a disaster.

With grow-by-one, *every* add after the first copies the whole list. The copies are $1 + 2 + 3 + \dots + (n-1)$, which is about $\frac{n^2}{2}$. That is $\Theta(n^2)$ total and $\Theta(n)$ per add.

Growing by a fixed chunk, like 100 slots at a time, only divides that by 100. It is still $\Theta(n^2)$.

| Growth rule | Total copies for $n$ adds | Cost per add |
|---|---|---|
| +1 slot | about $n^2 / 2$ | $\Theta(n)$ |
| +100 slots | about $n^2 / 200$ | $\Theta(n)$ |
| ×2 capacity | less than $2n$ | amortized $O(1)$ |
| ×1.5 capacity | less than $3n$ | amortized $O(1)$ |

What makes the bank account work is that each resize leaves room proportional to the current size, so the next resize is a long way off. Any constant factor above 1 does that. Java's own `ArrayList` grows by about 1.5×, trading a little more copying for less wasted space.

> **Try it:** Start with capacity 1 and add 9 items at the end. Count the total number of item copies with doubling. Then count again with grow-by-one. Write both counts down; you should see the gap opening already.

## Java's ArrayList

`java.util.ArrayList` is exactly this structure, made sturdy for production. Knowing how it works tells you how to use it:

- `get(i)` and `set(i, x)`: $O(1)$. Use them freely.
- `add(x)` at the end: amortized $O(1)$.
- `add(0, x)` or `remove(0)` at the front: $O(n)$, since everything shifts. A loop that does this $n$ times is $O(n^2)$.
- If you know you'll add a million items, `new ArrayList<>(1_000_000)` sets the capacity up front and skips the resizes.

> **Try it:** Write a short Java program that adds 100,000 integers to an `ArrayList` with `add(value)`, then does the same with `add(0, value)`. Time both with `System.nanoTime()`. Which is slower, and roughly by how much? Explain it with the shifting cost.

## Key terms

- **Address:** the number of a slot in memory.
- **Array:** a fixed-length run of same-sized slots, side by side in memory.
- **Constant time, $O(1)$:** work that doesn't grow with $n$, like reading `a[i]`.
- **Interface:** a contract listing what operations a structure offers, not how they work.
- **Implementation:** a class that keeps an interface's promises in a particular way.
- **Capacity:** how many slots the backing array has (`items.length`).
- **Size:** how many of those slots hold list items.
- **Resize:** making a new array of a different capacity and copying the items over.
- **Amortized cost:** the cost per operation averaged over any sequence of operations, as a guarantee.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Section 1.2, "Interfaces" (the List interface), and Chapter 2, "Array-Based Lists", especially Section 2.1, "ArrayStack: Fast Stack Operations Using an Array", which covers growing, shrinking and the amortized proof.
- Tim Roughgarden, *Algorithms Illuminated, Part 1*, Chapter 2, "Asymptotic Notation", for more practice with the Big-O reasoning used here.
- Stanford Algorithms (Roughgarden), Part 1, "Asymptotic Analysis" lectures: a second explanation of why constant factors drop but growth rates don't.
