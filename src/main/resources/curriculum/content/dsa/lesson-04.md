## Nodes and references

An array keeps its items side by side, which is why indexing is fast and inserting in the middle is slow. A linked list takes the opposite approach: the items can live anywhere in memory, and each one tells you where the next one is.

Think of a scavenger hunt. Each clue sits in a different place, and each clue says where to find the next one. You can't jump to clue 7; you have to follow the chain from clue 1. But adding a new clue in the middle is easy: change one clue to point to the new one, and have the new one point to where the old one did. Nothing else moves.

Each clue in a linked list is a **node**: a small object holding one item and a **reference** to the next node. In Java a reference is the variable that "points to" an object, like an address on a clue card. The last node's reference is `null`, meaning "the hunt ends here."

```text
head -> [A] -> [B] -> [C] -> null
```

## A singly linked list

A **singly linked list** has nodes that point one way: forward. The list itself remembers three things:

- `head`: the first node.
- `tail`: the last node, so you can add at the end without walking the whole chain.
- `size`: how many nodes there are.

```java
public class SinglyLinkedList<T> implements Iterable<T> {

    // Both are null while the list is empty: there is no node to point to yet.
    private Node<T> head = null;
    private Node<T> tail = null;
    private int size = 0;

    public int size() {
        return size;
    }

    // push, pop, addLast, get and iterator go here.

    private static class Node<T> {

        private final T value;

        // null means this is the last node.
        private Node<T> next;

        Node(T value, Node<T> next) {
            this.value = value;
            this.next = next;
        }
    }
}
```

`Node` is a **nested class**: it lives inside the list because nothing outside needs it. It's `static` because a node doesn't need to reach back to the list that owns it.

Notice the comments by the `null`s. Your code style asks you to avoid `null` placeholders, and here they can't be avoided: an empty list has no first node, and the last node has nothing after it. Keep an eye on them. Every `null` is a special case you must handle, and later in this lesson you'll see a design that gets rid of them.

## Push and pop at the head

**Push** adds a node at the front. Make the new node point at the current head, then make it the head.

```java
public void push(T value) {
    Node<T> newNode = new Node<>(value, head);
    head = newNode;

    if (size == 0) {
        tail = newNode;
    }

    size++;
}
```

**Pop** removes the front node. Save its value, then move `head` along to the next node. The old first node has nothing pointing to it now, so the garbage collector will reclaim it.

```java
public T pop() {
    if (size == 0) {
        throw new NoSuchElementException("list is empty");
    }

    T frontValue = head.value;
    head = head.next;
    size--;

    if (size == 0) {
        tail = null;
    }

    return frontValue;
}
```

Both are $O(1)$: a few reference changes, no matter how long the list is. And there's no resizing, ever, because each node is its own small object. So a singly linked list makes a good stack, with the head as the top.

Look at the two `if (size == 0)` checks. Those are the empty-list special cases. Forget the one in `pop`, and after removing the last item `tail` still points at a node that's no longer in the list.

## Adding at the tail

With a `tail` reference, adding at the end is also $O(1)$: hook the new node onto the current tail, then move `tail` to it.

```java
public void addLast(T value) {
    Node<T> newNode = new Node<>(value, null);

    if (size == 0) {
        head = newNode;
    } else {
        tail.next = newNode;
    }

    tail = newNode;
    size++;
}
```

Add at the tail and remove at the head, and you have a queue where every operation is $O(1)$, with no circular array needed.

What you *can't* do quickly is remove the tail. To unhook the last node, you must set the second-to-last node's `next` to `null`, and the only way to find that node is to walk from the head. That's $O(n)$. The nodes only point forward.

> **Try it:** On paper, start with an empty `SinglyLinkedList` and run `push("A")`, `push("B")`, `addLast("C")`. Draw the nodes and arrows after each step, and mark where `head` and `tail` point. What order are the items in from head to tail?

## Getting to position i

There's no address arithmetic in a linked list. To reach position `index`, you start at the head and follow `next` that many times.

```java
public T get(int index) {
    if (index < 0 || index >= size) {
        throw new IndexOutOfBoundsException("index " + index + ", size " + size);
    }

    Node<T> current = head;

    for (int step = 0; step < index; step++) {
        current = current.next;
    }

    return current.value;
}
```

That's $O(i)$, up to $O(n)$ for the last item. Compare that with the array list's $O(1)$. This is the main price of a linked list.

> **Try it:** Write a method `boolean contains(T target)` for `SinglyLinkedList`. Walk from `head` until you find a node whose value `equals` the target or you reach `null`. What is its worst-case running time?

## Doubly linked lists

A **doubly linked list** gives each node two references: `next` and `prev` (previous). Now you can walk either way, and from any node you can reach its neighbor on both sides. That fixes the tail problem: the last node's `prev` is the second-to-last node, so removing at either end is $O(1)$.

Think of a train. Each car is coupled to the one in front and the one behind. To take a car out of the middle, you uncouple it from both neighbors and couple those two together. Two couplings change, and the rest of the train doesn't care how long it is.

A plain doubly linked list has `null`s at both ends and `head` and `tail` that are `null` when the list is empty. Every operation has to check: is this the first node? The last? The only one? That's where linked-list bugs breed.

## The dummy node: no more special cases

Here's a neat fix from *Open Data Structures*. Add one extra node that holds no item, called a **dummy node** (or **sentinel**). Link the list into a ring through it:

- `dummy.next` is the first real node.
- `dummy.prev` is the last real node.
- The first node's `prev` is the dummy, and the last node's `next` is the dummy.

An empty list is just the dummy pointing to itself both ways.

```text
empty:    dummy <-> dummy (itself)
A, B, C:  dummy <-> [A] <-> [B] <-> [C] <-> back to dummy
```

Think of a running track with a starting line painted on it. The track has no ends, and the starting line marks where laps begin. The dummy is the starting line.

Now every real node *always* has a real node object on both sides, the dummy counting as one. No `null` checks at all.

```java
public class DoublyLinkedList<T> {

    // The dummy holds no item, so its value is null; it only marks where the ring starts and ends.
    private final Node<T> dummy = new Node<>(null);
    private int size = 0;

    private void addBefore(Node<T> successor, T value) {
        Node<T> newNode = new Node<>(value);
        Node<T> predecessor = successor.prev;

        newNode.prev = predecessor;
        newNode.next = successor;
        predecessor.next = newNode;
        successor.prev = newNode;

        size++;
    }

    private void unlink(Node<T> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        size--;
    }

    private static class Node<T> {

        private final T value;
        private Node<T> prev;
        private Node<T> next;

        Node(T value) {
            this.value = value;
            this.prev = this;
            this.next = this;
        }
    }
}
```

A new node starts linked to itself, so even its fields are never `null`. `addBefore` splices a node in front of any node, and `unlink` cuts one out. Both are $O(1)$, and both work the same for the front, the back, the middle, and an empty list.

Every list operation is now one of these two, applied to the right node:

- Add at the front: `addBefore(dummy.next, value)`.
- Add at the back: `addBefore(dummy, value)`, since the spot just before the dummy is the end of the ring.
- Remove the front or the back: `unlink(dummy.next)` or `unlink(dummy.prev)`.

To work at position `index`, you first find the node there. Because you can walk both ways, start from whichever end is closer, so the walk is at most $n/2$ steps:

```java
private Node<T> getNode(int index) {
    if (index < size / 2) {
        Node<T> current = dummy.next;

        for (int step = 0; step < index; step++) {
            current = current.next;
        }

        return current;
    }

    Node<T> current = dummy;

    for (int step = size; step > index; step--) {
        current = current.prev;
    }

    return current;
}
```

Asking for `getNode(size)` walks zero steps backward and returns the dummy itself, so `add(size(), value)`, which is `addBefore(getNode(index), value)`, lands at the end with no special case.

> **Try it:** Trace `addBefore(dummy, "X")` on an empty list. Before the call, `dummy.prev` and `dummy.next` are both `dummy`. Write down all four references the method sets. Afterwards, what are `dummy.next`, `dummy.prev`, `X.next` and `X.prev`?

## Arrays or links?

| Operation | Array-backed list | Doubly linked list |
|---|---|---|
| `get(i)` / `set(i, x)` | $O(1)$ | $O(\min(i, n - i))$ |
| Add or remove at the end | $O(1)$, add amortized | $O(1)$ |
| Add or remove at the front | $O(n)$ | $O(1)$ |
| Add or remove next to a node you already hold | $O(n)$ | $O(1)$ |
| Extra memory per item | none, plus spare capacity | two references and an object header |
| Walking items in order | very fast (items side by side) | slower (nodes scattered in memory) |

Linked lists win when you add and remove next to places you're already holding, such as cutting nodes in and out while you walk through. Array lists win at random access and, in practice, at plain loops: modern CPUs read memory in chunks, so neighbors in an array arrive almost free, while each node in a linked list may be a separate trip to memory. Java's `java.util.LinkedList` is a doubly linked list, but `ArrayList` and `ArrayDeque` are usually faster for everyday work.

## Iterators

Here's a trap. On a linked list, this loop looks $O(n)$ but isn't:

```java
for (int index = 0; index < names.size(); index++) {
    System.out.println(names.get(index));
}
```

Each `get(index)` walks from the head. The walks cost $0 + 1 + 2 + \dots + (n-1)$, about $n^2/2$ steps: $O(n^2)$.

The fix is an **iterator**: an object that remembers where you are in the walk, so each step is one hop. Java's `Iterator` interface has `hasNext()` and `next()`. A class that hands one out implements `Iterable`, and then the enhanced `for` loop works on it.

```java
@Override
public Iterator<T> iterator() {
    return new NodeIterator();
}

private class NodeIterator implements Iterator<T> {

    // Becomes null once the walk has gone past the last node.
    private Node<T> current = head;

    @Override
    public boolean hasNext() {
        return current != null;
    }

    @Override
    public T next() {
        if (current == null) {
            throw new NoSuchElementException();
        }

        T value = current.value;
        current = current.next;

        return value;
    }
}
```

`NodeIterator` is not `static`, so it can read the list's `head`. Now `for (String name : names)` runs in $O(n)$.

> **Try it:** Fill a `java.util.LinkedList<Integer>` with 50,000 numbers. Time a loop that uses `get(index)` and one that uses `for (Integer number : list)`, with `System.nanoTime()`. Then do the same with an `ArrayList`. Explain the four times using the table above.

## Common bugs

Linked-list code goes wrong in a few classic ways. Draw boxes and arrows whenever you write it.

**Losing the rest of the list.** Order matters when you change references. Here is a broken "insert after":

```java
newNode.next = node.next; // must come first
node.next = newNode;
```

Swap those two lines and `node.next = newNode` runs first. Then `newNode.next = node.next` makes the new node point at *itself*, and every node that used to come after `node` has nothing pointing to it. They're gone. Rule of thumb: **hook the new node onto the rest of the chain before you redirect anything to it.**

**Forgetting the ends.** In the singly linked list, forgetting to set `tail` when the first node is added, or to clear it when the last one is removed. The dummy node exists to make this bug impossible.

**Walking off the end.** Calling `.next` or `.value` on `null` throws a `NullPointerException`. Check the loop's stopping condition: should it stop *at* the last node or *after* it?

**Off by one in the walk.** To reach position `index`, you hop `index` times from the first node, not `index + 1`.

**Forgetting `size`.** Every add needs `size++` and every remove `size--`, or `get` and the bounds checks quietly break.

> **Try it:** Write `removeLast()` for `SinglyLinkedList`. Handle three cases: empty (throw), one node (head and tail both become `null`), and longer (walk to the second-to-last node). Draw each case first. Then write the same method for `DoublyLinkedList` and compare the length.

## Key terms

- **Node:** a small object holding one item and references to its neighbor or neighbors.
- **Reference:** a variable that points to an object, like an address.
- **Singly linked list:** nodes that each point to the next one only.
- **Head / tail:** the first and last nodes of a list.
- **Doubly linked list:** nodes that point to both the next and the previous node.
- **Dummy node (sentinel):** an extra node with no item that joins the list into a ring, so there are no `null` special cases.
- **Iterator:** an object that walks a structure one item at a time, remembering its place.
- **Iterable:** a type that can hand out an iterator, so the enhanced `for` loop works on it.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 3, "Linked Lists": Section 3.1, "SLList: A Singly-Linked List", and Section 3.2, "DLList: A Doubly-Linked List", which introduces the dummy node used here. Section 3.3, "SEList", is an optional look at a hybrid of arrays and links.
- Tim Roughgarden, *Algorithms Illuminated, Part 2*, Chapter 7, "Graphs: The Basics", where adjacency lists use the same idea of items pointing to their neighbors.
- Stanford Algorithms (Roughgarden), Part 2, the graph representation lectures, for where linked structures show up next.
