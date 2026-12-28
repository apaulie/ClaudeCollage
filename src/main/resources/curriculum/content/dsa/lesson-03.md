## Three structures with fewer promises

The list from the last lesson lets you add, remove and read anywhere. Often you don't need all that. You only ever touch the ends. When you promise less, you can usually deliver it faster and more simply.

This lesson covers three such structures. They differ only in *which end* things go in and come out:

- A **stack**: in and out at the same end.
- A **queue**: in at one end, out at the other.
- A **deque**: in and out at both ends.

All three are interfaces in the sense of the last lesson: a menu of operations. Below you'll build array-backed kitchens for them where every operation is $O(1)$ (amortized, when the array has to grow).

## Stacks: last in, first out

Think of a stack of plates in a cafeteria. You put a clean plate on top, and you take a plate off the top. The plate you put on last is the first one you take. That rule is **LIFO**: **last in, first out**.

A stack has three main operations:

- `push(x)`: put `x` on top.
- `pop()`: take the top item off and return it.
- `peek()`: look at the top item without taking it.

The browser's Back button is a stack. Each page you visit gets pushed. Back pops the most recent one.

The array-backed list already gives you a stack for free. Treat the *end* of the list as the top. `push(x)` is `add(size(), x)`, and `pop()` is `remove(size() - 1)`. Nothing ever shifts, because nothing comes after the end. So `push` is amortized $O(1)$ and `pop` and `peek` are $O(1)$.

The one thing to avoid is using the *front* of an array list as the top. Then every push and pop shifts the whole list, and each costs $O(n)$.

> **Try it:** On paper, start with an empty stack and run: `push(3)`, `push(7)`, `pop()`, `push(2)`, `push(9)`, `pop()`, `pop()`. Write the stack after each step, top on the right. What do the three pops return, in order?

## Queues: first in, first out

Now think of the line at the DMV. New people join at the back. The person at the front gets served next. Whoever arrived first leaves first. That rule is **FIFO**: **first in, first out**.

A queue's operations:

- `add(x)` (also called **enqueue** or `offer`): join at the back.
- `remove()` (also called **dequeue** or `poll`): leave from the front, and return that item.
- `peek()`: look at the front item.

A printer's job list is a queue. So is a web server's list of requests waiting to be handled.

Here the array list lets you down. Adding at the back is fine, but removing from the front is `remove(0)`, which shifts every item: $O(n)$. You need a different idea.

## The circular array

The trick is to stop moving the people and move the *front* instead. Keep an index called `front` that says where the queue starts. When someone leaves, don't shift anyone; just move `front` one slot to the right.

That alone leaves a problem. As items come and go, the queue creeps rightward and runs off the end of the array, while empty slots pile up at the start.

So bend the array into a ring. When you step past the last slot, wrap around to slot 0. Picture seats around a round table instead of a row: there is no "end," only "the next seat." An array used this way is a **circular array** (also called a **ring buffer**).

You need two numbers:

- `front`: the slot of the first item.
- `size`: how many items are in the queue.

The slot just past the back is then `front + size`, wrapped around the ring. The wrapping is done with `%`, the remainder operator:

$$\text{back slot} = (\text{front} + \text{size}) \bmod \text{capacity}.$$

## Wrapping with modular arithmetic

`%` gives the remainder after division: `7 % 4` is 3, `8 % 4` is 0, `2 % 4` is 2. Using remainders to wrap numbers around is **modular arithmetic**. You already do it with a clock. It's 10 o'clock; 5 hours later it's 3, because $(10 + 5) \bmod 12 = 3$.

With a capacity of 4, the slots are 0, 1, 2, 3. Stepping forward from slot 3 gives $(3 + 1) \bmod 4 = 0$, back to the start. Every index you compute this way lands inside the array.

Here is the queue:

```java
import java.util.NoSuchElementException;

public class CircularQueue<T> {

    private Object[] items = new Object[4];
    private int front = 0;
    private int size = 0;

    public int size() {
        return size;
    }

    public void add(T value) {
        if (size == items.length) {
            resize();
        }

        int backSlot = (front + size) % items.length;
        items[backSlot] = value;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T remove() {
        if (size == 0) {
            throw new NoSuchElementException("queue is empty");
        }

        T frontValue = (T) items[front];

        // Clear the slot so the garbage collector can reclaim what it pointed to.
        items[front] = null;
        front = (front + 1) % items.length;
        size--;

        return frontValue;
    }

    private void resize() {
        Object[] biggerItems = new Object[2 * items.length];

        for (int offset = 0; offset < size; offset++) {
            biggerItems[offset] = items[(front + offset) % items.length];
        }

        items = biggerItems;
        front = 0;
    }
}
```

Both `add` and `remove` do a constant amount of work, so they are $O(1)$, with `add` amortized because of `resize`.

Look closely at `resize`. It can't just copy slot 0 to slot 0, slot 1 to slot 1, and so on, because the queue may wrap around the end. Instead it walks the queue *in order*, starting at `front`, and lays it out straight in the new array starting at slot 0. Then `front` resets to 0.

**A worked trace.** Capacity 4, starting empty.

1. `add("A")`, `add("B")`, `add("C")`: they go in slots 0, 1, 2. `front = 0`, `size = 3`.
2. `remove()` returns A. `front = 1`, `size = 2`.
3. `remove()` returns B. `front = 2`, `size = 1`.
4. `add("D")`: back slot is $(2 + 1) \bmod 4 = 3$. Slot 3.
5. `add("E")`: back slot is $(2 + 2) \bmod 4 = 0$. It wraps to slot 0.

The array now reads `[E, _, C, D]` with `front = 2`. In queue order that is C, D, E, which is right.

> **Try it:** Continue the trace. Do `add("F")`, then `add("G")`. Which slot does F go into? G finds the array full, so `resize` runs: write out the new array of capacity 8 and the new `front`, and check the queue order is still C, D, E, F, G.

## Deques: both ends

A **deque** (say "deck", short for **double-ended queue**) lets you add and remove at both the front and the back:

- `addFirst(x)` and `addLast(x)`
- `removeFirst()` and `removeLast()`
- `peekFirst()` and `peekLast()`

A deque can act as a stack (use one end only) or as a queue (add at one end, remove at the other). It's the Swiss Army knife of the three.

The circular array handles it with two more methods. `addLast` and `removeFirst` are the queue's `add` and `remove`. The new ones move in the other direction:

```java
public void addFirst(T value) {
    if (size == items.length) {
        resize();
    }

    front = (front - 1 + items.length) % items.length;
    items[front] = value;
    size++;
}

@SuppressWarnings("unchecked")
public T removeLast() {
    if (size == 0) {
        throw new NoSuchElementException("deque is empty");
    }

    int backSlot = (front + size - 1) % items.length;
    T backValue = (T) items[backSlot];
    items[backSlot] = null;
    size--;

    return backValue;
}
```

`addFirst` steps `front` one slot *backward* and puts the new item there. Notice the `+ items.length`. In Java, `%` on a negative number gives a negative answer: `-1 % 4` is `-1`, not 3. When `front` is 0, `(0 - 1) % 4` would be `-1`, and `items[-1]` throws an exception. Adding the capacity first keeps the number positive: $(0 - 1 + 4) \bmod 4 = 3$, the last slot, which is the slot "just before" 0 on the ring. (Java also has `Math.floorMod(front - 1, items.length)`, which does the same thing.)

`removeLast` finds the last item at `front + size - 1`, wrapped.

All four operations are $O(1)$, with the adds amortized.

> **Try it:** Starting with an empty deque of capacity 4 (`front = 0`), run `addFirst(1)`, `addFirst(2)`, `addLast(3)`. Write down the array and `front` after each step. Then say what `removeLast()` and `removeFirst()` return.

## Where stacks show up

**Undo.** An editor pushes each change onto a stack. Ctrl+Z pops the most recent change and reverses it. Redo is often a second stack that holds what you undid.

**The call stack.** When a method calls another method, Java saves where it was (its local variables and the line to come back to) in a **stack frame** and pushes it onto the **call stack**. When the called method returns, its frame is popped and the caller picks up where it left off. Recursion that never stops keeps pushing frames until the stack runs out of room, and you get a `StackOverflowError`.

**Bracket matching.** Checking that `(`, `[` and `{` in code are properly closed is a classic stack job. Every opening bracket is a promise to close it later, and the most recent promise must be kept first.

```java
public static boolean isBalanced(String text) {
    Deque<Character> openBrackets = new ArrayDeque<>();

    for (char symbol : text.toCharArray()) {
        if (symbol == '(' || symbol == '[' || symbol == '{') {
            openBrackets.push(symbol);
        } else if (symbol == ')' || symbol == ']' || symbol == '}') {
            if (openBrackets.isEmpty()) {
                return false;
            }

            char lastOpened = openBrackets.pop();

            if (!matches(lastOpened, symbol)) {
                return false;
            }
        }
    }

    return openBrackets.isEmpty();
}

private static boolean matches(char opening, char closing) {
    if (opening == '(') {
        return closing == ')';
    }

    if (opening == '[') {
        return closing == ']';
    }

    return closing == '}';
}
```

There are three ways to fail: a closing bracket with nothing open, a closing bracket of the wrong kind, and brackets still open at the end. Each character is handled once, so it runs in $O(n)$.

> **Try it:** Trace `isBalanced("([)]")` by hand, writing the stack after each character. At which character does it return `false`, and why? Then trace `"{[()()]}"`.

## Where queues show up

Queues are for being fair: first come, first served. Print jobs, web requests and messages between programs all wait in queues.

They also drive **breadth-first search (BFS)**, which explores a network one "ring" at a time: first everything one step away, then everything two steps away, and so on. Think of finding everyone within a few handshakes of you. The queue holds the places discovered but not yet explored, and FIFO order makes sure nearer places are explored before farther ones.

```java
public static List<String> breadthFirstOrder(Map<String, List<String>> neighbors, String start) {
    List<String> visitOrder = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    Deque<String> waiting = new ArrayDeque<>();

    seen.add(start);
    waiting.addLast(start);

    while (!waiting.isEmpty()) {
        String current = waiting.removeFirst();
        visitOrder.add(current);

        for (String next : neighbors.getOrDefault(current, List.of())) {
            if (seen.add(next)) {
                waiting.addLast(next);
            }
        }
    }

    return visitOrder;
}
```

(`seen.add(next)` returns `true` only the first time `next` is added, so each place joins the queue once.) You'll study BFS properly in the graphs lesson. For now, notice that swapping the queue for a stack changes the order completely.

## Java's ArrayDeque

Java ships a circular-array deque: `java.util.ArrayDeque`. It is the right default for both stacks and queues.

| You want | Declare | Use |
|---|---|---|
| A stack | `Deque<T> stack = new ArrayDeque<>();` | `push`, `pop`, `peek` |
| A queue | `Queue<T> queue = new ArrayDeque<>();` | `offer`, `poll`, `peek` |
| A deque | `Deque<T> deque = new ArrayDeque<>();` | `addFirst`, `addLast`, `pollFirst`, `pollLast` |

A few things worth knowing:

- Its stack methods work at the *front*: `push` is `addFirst` and `pop` is `removeFirst`.
- `remove()` and `pop()` throw an exception on an empty deque; `poll()` returns `null` instead.
- It won't store `null`, since `null` is how `poll` says "empty."
- Avoid the old `java.util.Stack` class. It dates from Java 1.0, extends `Vector`, and pays for thread locking you don't need. Its own documentation recommends `ArrayDeque` instead.

> **Try it:** Write a method `reverse(String text)` that pushes every character onto an `ArrayDeque<Character>` and then pops them all into a `StringBuilder`. Why does a stack reverse things?

## Key terms

- **Stack:** a structure where the last item added is the first removed (LIFO).
- **Queue:** a structure where the first item added is the first removed (FIFO).
- **Deque:** a double-ended queue, with adds and removes at both ends.
- **Push / pop / peek:** add to the top, remove from the top, look at the top.
- **Enqueue / dequeue:** add to the back, remove from the front.
- **Circular array (ring buffer):** an array whose indexes wrap from the last slot back to slot 0.
- **Modular arithmetic:** arithmetic with wraparound, using the remainder `%`.
- **Call stack:** the stack of frames Java keeps for the methods currently running.
- **Breadth-first search (BFS):** exploring a graph nearest-first, using a queue.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Section 1.2.1, "The Queue, Stack, and Deque Interfaces", then Section 2.3, "ArrayQueue: An Array-Based Queue", and Section 2.4, "ArrayDeque: Fast Deque Operations Using an Array". They build the same circular array with slightly different bookkeeping.
- Tim Roughgarden, *Algorithms Illuminated, Part 2*, Chapter 8, "Graph Search and Its Applications", for breadth-first search and why it needs a queue.
- Stanford Algorithms (Roughgarden), Part 2, the graph search lectures on breadth-first and depth-first search.
