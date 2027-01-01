## Things that branch

Lists put items in a line. Lots of real things aren't a line; they **branch**:

- Folders on your computer: `/home` holds `ap`, which holds `projects` and `Documents`, and so on.
- A company org chart: a boss, the people who report to them, the people who report to *them*.
- A family tree.

A structure shaped like that is a **tree**. Drawn out, it looks like an upside-down tree, with the trunk at the top:

```text
            /home
           /     \
         ap       lab
        /  \        \
 projects  notes   backups
```

Tree words, using that picture:

| Word | Meaning | In the picture |
|---|---|---|
| **node** | one item in the tree | each name |
| **root** | the node at the top, with nothing above it | `/home` |
| **child** | a node directly below another | `ap` and `lab` are children of `/home` |
| **parent** | the node directly above | `ap` is the parent of `notes` |
| **leaf** | a node with no children | `projects`, `notes`, `backups` |
| **depth** of a node | how many steps down from the root | `notes` has depth 2 |
| **height** of the tree | the most steps from the root down to any leaf | 2 |

Every node except the root has exactly one parent. That's what makes it a tree: there's exactly one path from the root to any node.

## Binary trees

A **binary tree** is a tree where each node has at most two children, called **left** and **right**. It's the kind interviews ask about most.

In Java, a node holds a value and references to its two children, just like a linked-list node holds a reference to the next one (lesson 4):

```java
public class TreeNode {

    private final int value;

    // null means there's no child on that side.
    private TreeNode left = null;
    private TreeNode right = null;

    public TreeNode(int value) {
        this.value = value;
    }

    // The getters value(), left() and right(), and setters for the children, go here.
}
```

Here's the tree the rest of this lesson uses:

```text
          8
        /   \
       3     10
      / \      \
     1   6      14
        / \
       4   7
```

## Trees and recursion fit together

Here's the idea that makes tree code short: **every child is the root of its own smaller tree.** The node 3 and everything under it is a complete tree by itself, called a **subtree**.

So a tree question can almost always be answered like this: answer it for the left subtree, answer it for the right subtree (both by recursion), then combine. The base case is an empty tree, which is `null`.

**Counting the nodes:**

```java
public static int countNodes(TreeNode node) {
    if (node == null) {
        return 0;
    }

    int leftCount = countNodes(node.left());
    int rightCount = countNodes(node.right());

    return 1 + leftCount + rightCount;
}
```

"The size of a tree is me, plus the size of my left side, plus the size of my right side."

**The height:**

```java
public static int height(TreeNode node) {
    if (node == null) {
        return -1;
    }

    int leftHeight = height(node.left());
    int rightHeight = height(node.right());

    return 1 + Math.max(leftHeight, rightHeight);
}
```

An empty tree has height $-1$, so that a single node comes out as $1 + \max(-1, -1) = 0$. (Some books count a single node as height 1 instead. Either is fine if you're consistent; say which one you mean in an interview.)

Both visit every node once, so both are $O(n)$. The call stack gets as deep as the tree is tall, so they use $O(h)$ memory, where $h$ is the height.

> **Try it:** On the example tree, work out `countNodes` and `height` by hand, starting from the leaves and going up. Write each node's count and height next to it on a drawing of the tree.

## Four ways to walk a tree

With a list there's one obvious order: front to back. A tree has several, and each is useful for something. The three recursive ones only differ in **when you visit the node itself** compared to its subtrees.

**Preorder: node, then left, then right.**

```java
public static void preorder(TreeNode node, List<Integer> visited) {
    if (node == null) {
        return;
    }

    visited.add(node.value());
    preorder(node.left(), visited);
    preorder(node.right(), visited);
}
```

**Inorder: left, then node, then right.** Move `visited.add` between the two calls.

**Postorder: left, then right, then node.** Move `visited.add` after both calls.

On the example tree:

| Walk | Order | Good for |
|---|---|---|
| Preorder | 8, 3, 1, 6, 4, 7, 10, 14 | copying a tree; printing a folder listing (folder before its contents) |
| Inorder | 1, 3, 4, 6, 7, 8, 10, 14 | a binary search tree comes out sorted (below) |
| Postorder | 1, 4, 7, 6, 3, 14, 10, 8 | deleting, or adding up sizes (children before parent, like `du`) |

A trick for remembering: the name says where the node goes. **Pre** = before its children, **in** = in between, **post** = after.

The fourth walk is **level order**: row by row from the top, left to right. That's breadth-first search from lesson 3, with a queue:

```java
public static List<Integer> levelOrder(TreeNode root) {
    List<Integer> visited = new ArrayList<>();
    Deque<TreeNode> waiting = new ArrayDeque<>();

    if (root != null) {
        waiting.addLast(root);
    }

    while (!waiting.isEmpty()) {
        TreeNode current = waiting.removeFirst();
        visited.add(current.value());

        if (current.left() != null) {
            waiting.addLast(current.left());
        }

        if (current.right() != null) {
            waiting.addLast(current.right());
        }
    }

    return visited;
}
```

On the example: 8, 3, 10, 1, 6, 14, 4, 7.

All four visit every node once: $O(n)$.

> **Try it:** Draw this tree: root 5, left child 2, right child 9, and 2 has a right child 3. Write out its preorder, inorder, postorder and level order by hand. Then check the inorder one: is it sorted?

## Binary search trees

Look again at the example tree. Every node has a rule: **everything in its left subtree is smaller, and everything in its right subtree is bigger.**

- Under 8: the left side (3, 1, 6, 4, 7) is all smaller than 8. The right side (10, 14) is all bigger.
- Under 3: left side 1 is smaller; right side (6, 4, 7) is bigger.

A binary tree that follows that rule everywhere is a **binary search tree (BST)**.

It's binary search (lesson 1), built into the shape of the tree. At every node, one comparison tells you which half to throw away.

Think of a "20 questions" game for numbers: "is it less than 8?" Yes: go left. "Less than 3?" No: go right. Each answer cuts off a whole branch.

**Searching:**

```java
public static boolean contains(TreeNode node, int target) {
    TreeNode current = node;

    while (current != null) {
        if (target == current.value()) {
            return true;
        }

        if (target < current.value()) {
            current = current.left();
        } else {
            current = current.right();
        }
    }

    return false;
}
```

Find 7 in the example tree:

| At | Compare | Go |
|---|---|---|
| 8 | 7 < 8 | left |
| 3 | 7 > 3 | right |
| 6 | 7 > 6 | right |
| 7 | 7 = 7 | found |

Four nodes checked out of eight. The search walks one path from the root down, so it costs $O(h)$, the height of the tree.

**Inserting** walks the same path. When it falls off the bottom (hits `null`), that empty spot is exactly where the new value belongs. Insert 5: 5 < 8 go left, 5 > 3 go right, 5 < 6 go left, 5 > 4 go right, empty: 5 becomes the right child of 4.

This is why inorder matters: since smaller is always left and bigger always right, an inorder walk of a BST gives the values in **sorted order**. You saw 1, 3, 4, 6, 7, 8, 10, 14 above.

> **Try it:** Start with an empty BST and insert 50, 30, 70, 20, 40, 60, 80, in that order. Draw the tree after each insert. Then search for 65: which nodes do you check before giving up?

## Why height is everything

A BST's search, insert and delete all cost $O(h)$. So the real question is: how tall is the tree?

If the tree is **balanced**, with each level full before the next starts, the height is about $\log_2 n$ (each level doubles the number of nodes). A million nodes fit in about 20 levels, so a search checks about 20 nodes.

But the tree's shape depends on the **order you insert**. Insert 1, 2, 3, 4, 5 in order, and every new value is bigger than everything so far, so it always goes right:

```text
1
 \
  2
   \
    3
     \
      4
       \
        5
```

That's a linked list wearing a tree costume. Height $n - 1$, and search is $O(n)$.

| Insert order for 1 to 7 | Shape | Height | Search cost |
|---|---|---|---|
| 4, 2, 6, 1, 3, 5, 7 | balanced | 2 | about $\log n$ |
| 1, 2, 3, 4, 5, 6, 7 | a straight line | 6 | $n$ |

Real libraries fix this with **self-balancing** trees, which quietly rearrange nodes after inserts and deletes to keep the height near $\log n$. Java's `TreeMap` and `TreeSet` use one called a red-black tree. You won't need to write one in an interview, but you should know why they exist: to guarantee $O(\log n)$ no matter what order the data arrives in.

## TreeMap: a sorted map

Lesson 5 mentioned `TreeMap`. Now you know what's inside it: a balanced BST ordered by key. That makes it slower than a `HashMap` ($O(\log n)$ instead of $O(1)$), but it can answer questions a hash map can't:

```java
TreeMap<LocalDate, String> dueDates = new TreeMap<>();
dueDates.put(LocalDate.of(2027, 3, 1), "caliper-11");
dueDates.put(LocalDate.of(2027, 1, 15), "micrometer-07");
dueDates.put(LocalDate.of(2027, 2, 10), "torque-wrench-03");

LocalDate soonest = dueDates.firstKey();
LocalDate nextAfterFeb = dueDates.ceilingKey(LocalDate.of(2027, 2, 1));
```

`firstKey()` is the smallest date, January 15. `ceilingKey` finds the smallest key at or after a value, here February 10. Both are $O(\log n)$: walk down the tree.

| Question | `HashMap` | `TreeMap` |
|---|---|---|
| Value for this exact key? | $O(1)$ average | $O(\log n)$ |
| Smallest or largest key? | $O(n)$: check them all | $O(\log n)$ |
| Next key after this one? | $O(n)$ | $O(\log n)$ |
| All keys in order? | sort first: $O(n \log n)$ | inorder walk: $O(n)$ |

## Tree problems in interviews

Almost every tree interview problem follows the same recursive shape: handle `null`, ask both subtrees, combine. Some examples of how the "combine" step changes:

| Problem | What each call returns | Combine |
|---|---|---|
| Maximum depth | the height below here | $1 + \max(\text{left}, \text{right})$ |
| Same tree? | are these two subtrees identical? | values equal, and left same, and right same |
| Mirror (invert) the tree | the flipped subtree | swap left and right |
| Is it a valid BST? | is this subtree valid, with values between a low and high limit? | check this node, then pass tighter limits down |

That last one has a famous trap: checking only that each node's left child is smaller and right child is bigger isn't enough. In the example tree, if you swapped the 7 for a 9, node 6 would still have a bigger right child, but 9 is in 8's *left* subtree, where everything must be below 8. Each node has to fit the limits set by *all* of its ancestors, not just its parent.

## Key terms

- **Tree:** nodes connected so there's exactly one path from the root to each node.
- **Root / leaf:** the top node; a node with no children.
- **Binary tree:** a tree where each node has at most a left and a right child.
- **Subtree:** a node and everything below it, itself a tree.
- **Height:** the longest path from the root down to a leaf.
- **Preorder / inorder / postorder:** visit the node before, between or after its subtrees.
- **Level order:** row by row from the top, using a queue.
- **Binary search tree (BST):** a binary tree where everything left of a node is smaller and everything right is bigger.
- **Balanced tree:** a tree whose height stays near $\log n$.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 6, "Binary Trees": Section 6.1 covers traversals and Section 6.2, "BinarySearchTree", covers search and insert. Chapter 9, "Red-Black Trees", is the balancing used inside `TreeMap`, for the curious.
- Tech Interview Handbook, the "Tree" page.
- NeetCode 150, the "Trees" group: Invert Binary Tree, Maximum Depth of Binary Tree, Same Tree and Validate Binary Search Tree practice the patterns in the last section.
