## Dots and lines

A **graph** is a set of things and the connections between them. That's it. The things are called **nodes** (or **vertices**) and the connections are called **edges**.

Graphs are everywhere once you look:

| Graph | Nodes | Edges |
|---|---|---|
| A road map | towns | roads |
| Your home lab | machines | network links |
| A social network | people | friendships |
| Prerequisites | courses | "must take first" |
| A shop floor | spots you can stand on | one step to a neighbor |

A tree (lesson 8) is a special graph: connected, with exactly one path between any two nodes. A general graph can have **cycles** (loops you can walk around back to where you started) and more than one path between two nodes. That one difference is why graph code needs an extra tool: a way to remember where you've already been.

Here's the graph this lesson uses, six machines and their network links:

```text
  laptop --- router --- server
               |          |
            printer --- nas
                          |
                       backup
```

## Kinds of graphs

Three questions sort out most graphs:

- **Do edges have a direction?** A friendship goes both ways: that's **undirected**. A one-way street or "course A comes before course B" goes one way: that's **directed**, and the edges are drawn as arrows.
- **Do edges have a cost?** If every road has a length in miles, the graph is **weighted**. If every edge counts the same, it's **unweighted**.
- **Can you get from every node to every other?** If so, it's **connected**. If not, it falls into separate pieces called **components**, like islands.

This lesson sticks to unweighted graphs, which covers most interview questions. The example network is undirected and connected.

## Storing a graph

The usual way is an **adjacency list**: for each node, a list of its neighbors. ("Adjacent" means "next to.") In Java, a map from node to list does it:

```java
Map<String, List<String>> network = new HashMap<>();

network.put("laptop", List.of("router"));
network.put("router", List.of("laptop", "server", "printer"));
network.put("server", List.of("router", "nas"));
network.put("printer", List.of("router", "nas"));
network.put("nas", List.of("server", "printer", "backup"));
network.put("backup", List.of("nas"));
```

Because the graph is undirected, every edge shows up twice: `router` lists `server`, and `server` lists `router`.

The other way is an **adjacency matrix**: a grid of yes/no answers, row by row, "is there an edge from this node to that one?"

| | laptop | router | server | printer | nas | backup |
|---|---|---|---|---|---|---|
| laptop | | yes | | | | |
| router | yes | | yes | yes | | |
| server | | yes | | | yes | |
| ... | | | | | | |

| | Adjacency list | Adjacency matrix |
|---|---|---|
| Memory | $O(V + E)$ | $O(V^2)$ |
| Is there an edge from A to B? | walk A's list | $O(1)$ |
| List A's neighbors | $O(\text{number of neighbors})$ | $O(V)$: check the whole row |

Here $V$ is the number of nodes (vertices) and $E$ the number of edges. Most real graphs have far fewer edges than $V^2$, so adjacency lists are the default.

> **Try it:** Add a new machine, `camera`, connected to `printer` only. Write the two lines you'd change or add in the map. Why do you need to touch two entries?

## The visited set

Here's the trap. Lesson 8's tree walks just followed children and stopped at `null`. Try that on a graph and you loop forever: `router` leads to `server`, which leads to `nas`, which leads to `printer`, which leads back to `router`...

The fix is a **visited set** (lesson 5): before going to a node, check whether you've seen it, and mark it when you do.

Think of exploring a cave system and chalking an X on every cave you enter. When a tunnel leads to a cave with an X, you don't go in again. Without the chalk you'd walk in circles.

Both searches below use this. The only difference between them is **which place you explore next**.

## Breadth-first search: ripples in a pond

**Breadth-first search (BFS)** explores outward in rings, like ripples from a stone dropped in a pond. First every node one step away, then every node two steps away, then three.

You met it in lesson 3. The engine is a queue: nodes are explored in the order they were found, so nearer ones always come first.

This version records how many steps each node is from the start:

```java
public static Map<String, Integer> stepsFrom(Map<String, List<String>> graph, String start) {
    Map<String, Integer> steps = new HashMap<>();
    Deque<String> waiting = new ArrayDeque<>();

    steps.put(start, 0);
    waiting.addLast(start);

    while (!waiting.isEmpty()) {
        String current = waiting.removeFirst();
        int currentSteps = steps.get(current);

        for (String neighbor : graph.getOrDefault(current, List.of())) {
            if (!steps.containsKey(neighbor)) {
                steps.put(neighbor, currentSteps + 1);
                waiting.addLast(neighbor);
            }
        }
    }

    return steps;
}
```

The `steps` map does two jobs: it stores each distance, and it's the visited set (a node is visited once it has a distance).

Trace it from `laptop`:

| Take from queue | Its steps | New neighbors found | Queue after |
|---|---|---|---|
| laptop | 0 | router (1) | router |
| router | 1 | server (2), printer (2) | server, printer |
| server | 2 | nas (3) | printer, nas |
| printer | 2 | (nas already has a distance) | nas |
| nas | 3 | backup (4) | backup |
| backup | 4 | (none new) | empty |

So `backup` is 4 hops from `laptop`.

**The big fact about BFS:** in an unweighted graph, the first time BFS reaches a node is by a **shortest path**. That's because it finishes every node at distance 1 before any at distance 2, and so on. It can't reach a node "the long way" first. This makes BFS the go-to for "fewest steps", "fewest hops" and "shortest route" questions.

To get the path itself, not just its length, remember for each node *which node you found it from*. When you reach the goal, follow those "came from" links backward to the start, then reverse them. That's the core of the shortest-path part of your interview kit project.

> **Try it:** Trace `stepsFrom` starting at `printer` instead, with a table like the one above. Which nodes are farthest from `printer`, and how many steps away are they?

## Depth-first search: one tunnel at a time

**Depth-first search (DFS)** does the opposite. It picks one path and follows it as far as it can go. Only when it hits a dead end does it back up to the last fork and try the next branch.

Think of solving a hedge maze by keeping one hand on the wall: you go deep down one corridor, and when it dead-ends, you back up and try the next opening.

Recursion gives DFS for free, because the call stack remembers the forks:

```java
public static void depthFirst(
        Map<String, List<String>> graph, String current, Set<String> visited, List<String> order) {

    visited.add(current);
    order.add(current);

    for (String neighbor : graph.getOrDefault(current, List.of())) {
        if (!visited.contains(neighbor)) {
            depthFirst(graph, neighbor, visited, order);
        }
    }
}
```

From `laptop`, with the neighbor lists in the order written above:

| Call | Visits | Then tries |
|---|---|---|
| laptop | laptop | router |
| router | router | laptop (seen), server |
| server | server | router (seen), nas |
| nas | nas | server (seen), printer |
| printer | printer | router (seen), nas (seen): dead end, back up to nas |
| (back in nas) | | backup |
| backup | backup | nas (seen): dead end, everything returns |

DFS order: laptop, router, server, nas, printer, backup. Compare BFS order: laptop, router, server, printer, nas, backup. Same nodes, different order.

DFS can also use an explicit stack instead of recursion, the same way BFS uses a queue. That avoids a `StackOverflowError` on very deep graphs.

DFS does **not** find shortest paths. Here it reached `printer` by a 4-hop route (laptop, router, server, nas, printer) even though a 2-hop route exists.

## The cost of both

Each node enters the queue (or gets a DFS call) once, thanks to the visited check. Each node's neighbor list is walked once, so every edge is looked at once from each end. Total work:

$$O(V + E)$$

"The number of nodes plus the number of edges." On the example, 6 nodes and 6 edges. That's the best you can hope for, since you have to at least look at everything once.

## Which one to use

| Question | Use | Why |
|---|---|---|
| Fewest steps from A to B (unweighted) | BFS | it reaches every node by a shortest path first |
| Everything within 2 hops | BFS | it goes ring by ring |
| Can A reach B at all? | either | both find everything reachable |
| How many separate pieces (components)? | either | start a search from each unvisited node; count the starts |
| Does a directed graph have a cycle? | DFS | watch for a node that's still "in progress" on the current path |
| Order tasks so prerequisites come first | DFS (or a BFS variant) | this is called a **topological sort** |

**Counting components**, spelled out: loop over every node. If it isn't visited yet, that's a new component: add one to the count and run a search from it, which marks its whole piece as visited. Nodes in the same piece get skipped by the outer loop after that. Picture counting islands on a map by coloring each one as you find it.

## Graphs hiding in problems

Many interview problems are graph problems in disguise. The skill is noticing, then asking: "what are the nodes, and what are the edges?"

- **A grid** (a map, a maze, a shop floor): each open cell is a node, and its edges go to the cells directly up, down, left and right. "Fewest moves from here to there" is then BFS.
- **Word ladder** ("turn COLD into WARM one letter at a time"): each word is a node, with an edge to every word one letter different.
- **Course schedule**: courses are nodes, and "take A before B" is a directed edge from A to B. "Can I finish every course?" is "is there a cycle?"

Once you've named the nodes and edges, the search code is the same BFS or DFS you've seen here.

> **Try it:** Courses: Math must come before Physics, Physics before Robotics, and Math before Coding. Draw it as a directed graph. Write down an order you could take all four courses in. Then add an edge "Robotics before Math". Why can't you finish now?

## Key terms

- **Graph:** a set of nodes and edges connecting them.
- **Node (vertex) / edge:** a thing, and a connection between two things.
- **Directed / undirected:** edges go one way, or both ways.
- **Weighted:** edges have a cost, like a distance.
- **Cycle:** a path that comes back to where it started.
- **Component:** a piece of a graph where every node can reach every other.
- **Adjacency list:** for each node, a list of its neighbors.
- **Breadth-first search (BFS):** exploring in rings outward with a queue; finds shortest paths in unweighted graphs.
- **Depth-first search (DFS):** following one path as deep as it goes before backing up; uses a stack or recursion.
- **$O(V + E)$:** the cost of BFS or DFS: every node and edge looked at a constant number of times.

## Going further

- Pat Morin, *Open Data Structures* (Java edition), Chapter 12, "Graphs": Sections 12.1 and 12.2 compare the adjacency matrix and adjacency list, and Section 12.3 covers breadth-first and depth-first search.
- Tech Interview Handbook, the "Graph" and "Matrix" pages, for how grid problems become graph problems.
- NeetCode 150, the "Graphs" group: Number of Islands, Clone Graph and Course Schedule practice components, copying with a visited map and cycle finding.
