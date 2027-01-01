## What interviewers are really checking

The last eleven lessons were about *what* to know. This one is about *how to show it* when someone is watching.

Here's the surprise most people learn the hard way: a technical interview is not mainly a test of whether you get the right answer. The interviewer is trying to picture working with you. They're asking themselves:

- Do they ask good questions before diving in?
- Can I follow their thinking?
- When they get stuck, do they freeze, or do they work the problem?
- Do they check their own work?
- Would I trust them with a real task on my team?

So a candidate who talks through a clear plan, writes a decent solution, and finds their own bug often beats one who silently writes a perfect answer. Your thinking is the product. If they can't hear it, they can't grade it.

## The kinds of interviews

| Round | What happens | Usually how long |
|---|---|---|
| Recruiter or phone screen | your background, why this job, pay range, logistics | 20 to 30 minutes |
| Technical screen | one or two coding problems in a shared editor | 45 to 60 minutes |
| Take-home | a small project you build on your own time | a few hours |
| On-site or "loop" | several rounds in a row: coding, design, behavioral | half a day |
| Behavioral | stories about past work, using STAR (below) | 30 to 45 minutes |

For junior roles at manufacturers, integrators and smaller shops, the coding problems are usually on the easier side, and a lot of weight goes on "can this person learn, communicate and get things done?" Your mix of hands-on shop work and self-taught software is a real story there, and the behavioral section of this lesson is how you tell it.

## A plan for every coding problem

Nerves make people skip steps. Having the same plan every time means you don't have to think about *what to do next*; you just do the next step. Here are six:

| Step | What you do | What you might say |
|---|---|---|
| 1. Understand | repeat the problem back; ask about the input | "So the input is an array of integers. Can it be empty? Can there be negatives or repeats?" |
| 2. Examples | work one small example by hand, plus an edge case | "Let me try `{3, 8, 11, 5}` with target 13... and the empty array." |
| 3. Brute force | say the simplest idea that works, and its Big-O | "I could try every pair. That's $O(n^2)$. It works; let me see if I can do better." |
| 4. Improve | look for the pattern from lessons 5 to 11 | "I keep asking 'have I seen the number I need?' A hash map answers that in $O(1)$." |
| 5. Code | write it, narrating as you go | "I'll loop once; for each number I compute what I need and check the map." |
| 6. Test | run your example through your code, line by line | "First pass: needed is 10, not in the map, so I add 3 at index 0..." |

Finish by stating the final time and memory cost: "$O(n)$ time and $O(n)$ extra memory for the map."

**Step 1 is not a formality.** Questions like "can the input be empty?" and "what should I return if there's no answer?" are exactly what the interviewer is waiting to see. Real tasks at work come with missing details too.

**Step 3 matters even if you know the clever answer.** Saying the brute force first shows you can always produce *something* that works, and it gives you a Big-O to beat. If you run out of time later, a working brute force scores far better than half of a clever idea.

> **Try it:** Pick any problem from lessons 5 to 11 (two sum, longest substring without repeats, climbing stairs). Set a 25-minute timer and go through all six steps out loud, alone, as if someone were listening. Record yourself on your phone if you can. Listen back: where did you go quiet?

## Thinking out loud

Talking while you think feels strange at first. It gets easier with practice, and a few kinds of sentences carry most of the load:

- **Saying what you're trying:** "I'm going to try sorting first and see if that helps."
- **Saying why you dropped an idea:** "Sorting would lose the original positions, and the problem wants indexes back. So not that."
- **Naming the pattern:** "This is 'longest run that follows a rule', which sounds like a sliding window."
- **Flagging a risk:** "I need to be careful with the empty array here."
- **Asking for a moment:** "Let me think about this for a minute." Then think, quietly. A short pause you announced is fine; a long silence you didn't is what worries interviewers.

It's also fine to write things down before coding. A list of steps, a small drawing of the array, a table like the traces in these readings: interviewers see that as organized, not slow.

## When you're stuck

Everyone gets stuck. What you do next is what gets graded.

1. **Go back to a small example.** Solve it by hand, slowly, and watch what your hands are doing. The method is often hiding in there.
2. **Run through the patterns** like a checklist: would a hash map help? Is the input sorted, or could I sort it? Is it "in a row" (window)? Is it a tree or graph (recursion, BFS)? "Most" or "fewest" with choices (DP)? "k biggest" (heap)?
3. **Solve an easier version.** What if there were no repeats? What if the array were sorted?
4. **Say where you're stuck.** "I have the brute force, and I think a map helps, but I'm not sure what the key should be." Interviewers often give hints, and taking a hint well counts in your favor.

## Testing your own code

When you think you're done, you're not. Walk through your code with a real example, one line at a time, writing the variables down, just like the trace tables in these lessons. Then try edge cases:

| Edge case | Why it breaks things |
|---|---|
| empty input | loops that assume at least one item; `array[0]` |
| one item | "compare with the next one" logic |
| all the same value | duplicates, ties |
| already sorted, or reversed | worst cases for some algorithms |
| the answer is at the very start or very end | off-by-one errors in loop bounds |
| very large numbers | `int` overflow (lesson 1's `low + (high - low) / 2`) |

Finding your own bug during the test step is a *good* moment in an interview. It shows exactly the habit they want.

## Object-oriented design questions

Some interviews ask you to design a small system in classes, with no running code: "design a parking garage", "design a library checkout system", "design a vending machine". They want to see that you can turn a fuzzy description into sensible pieces.

A plan that works:

1. **Ask what it must do.** Who uses it? What are the main actions? What's out of scope? ("Do we handle payments, or just tracking?")
2. **Find the nouns** in the description. They're candidate classes.
3. **Find the verbs.** They're candidate methods, on whichever class owns that job.
4. **Decide who knows what.** Each class should have one clear job.
5. **Walk through one use case** with your classes to check they fit together.

**Example: a library that lends out books.** "Members borrow books. Each book can be borrowed by one member at a time, for two weeks. Members can have up to five books. Overdue books get flagged."

Nouns: member, book, loan, library. Verbs: borrow, return, flag overdue.

| Class | Knows | Does |
|---|---|---|
| `Book` | title, ID, whether it's on loan | |
| `Member` | name, ID, their current loans | can they borrow more? (fewer than 5) |
| `Loan` | which book, which member, due date | is it overdue? |
| `Library` | all books, members and loans | borrow, return, list overdue loans |

Notice `Loan` is its own class even though the description never says "loan" as a thing. It's where the due date lives, and it connects a member to a book. Spotting a class like that, one hiding in a verb ("borrow"), is what interviewers hope to see.

Then walk through it: "A member borrows a book. `Library.borrow` checks the book isn't on loan and the member has room, creates a `Loan` with a due date two weeks out, and records it on both." If the walk-through feels awkward, a class is probably doing someone else's job.

You don't need design patterns or long inheritance trees for junior interviews. Clear classes with one job each, and a walk-through that works, is a strong answer.

> **Try it:** Design a vending machine in the same way: ask three clarifying questions you'd want answered, list the nouns and verbs, make a "knows / does" table, and walk through "buy a drink with exact change" using your classes.

## Behavioral questions and STAR

Behavioral questions sound like "tell me about a time when...":

- ...you solved a hard problem.
- ...you made a mistake.
- ...you disagreed with someone.
- ...you learned something new quickly.
- ...you had too much to do.

The interviewer wants a real story, with enough detail to believe it, told in about two minutes. **STAR** is a shape that keeps a story on track:

| Part | Question it answers | Share of the story |
|---|---|---|
| **S**ituation | where were you, what was going on? | short, 1 or 2 sentences |
| **T**ask | what was your job in it? | short, 1 sentence |
| **A**ction | what did **you** do, step by step? | the biggest part |
| **R**esult | what happened, ideally with a number? What did you learn? | 1 or 2 sentences |

The most common mistake is spending all the time on the situation and then rushing the action. The action is where you show how you think and work. The second most common is saying "we" the whole time. Teams matter, but the interviewer is hiring *you*: say what *you* did.

Here's the shape with made-up details, so you can see the proportions:

> **Situation:** At a warehouse job, pick lists were printed once a morning, and rush orders that came in later kept getting missed. **Task:** I was asked to find a way to stop missing them. **Action:** I tracked a week of missed orders in a notebook and found they all arrived after 9 AM. I suggested a second print at 11, then wrote a small spreadsheet so the lead could see late orders at a glance. I showed it to the shift lead, adjusted the columns after their feedback, and trained the other two pickers on it. **Result:** Missed rush orders went from about four a week to none over the next month, and the second print became standard.

## Build your story bank

Don't make stories up on the spot. Before interviews, write five or six real stories from your own work in STAR form, and practice telling each one out loud. One good story can answer several questions: a story about fixing a tricky problem can also be your "learned something quickly" story.

Places to look in your own background:

- **Shop and panel work:** a time a schematic didn't match what was in front of you, or you caught an error before it went out the door.
- **Driving, security and corrections:** times you stayed calm under pressure, followed a procedure exactly, or handled a difficult person.
- **Your own software projects:** a bug that took a long time to find, a design you changed your mind about, a tool you built because you needed it (this app counts).
- **Learning on your own:** how you picked up a new tool or language without a class.

For each one, write down the numbers you can honestly stand behind: how many, how long, how much faster. Results with a number are the ones interviewers remember.

> **Try it:** Write one STAR story from your own work, on paper, using the table as a guide. Keep the action the longest part. Read it out loud with a timer: aim for under two minutes.

## Questions to ask them

Near the end, you'll get "do you have any questions for us?" Always have two or three. Good ones show you're picturing the actual job:

- "What does a normal week look like for someone in this role?"
- "What would you want a new person to have done by their third month?"
- "How does the team review code, and how do new people get feedback?"
- "What's the hardest part of this job that the listing doesn't mention?"

## Key terms

- **Brute force:** the simplest approach that works, usually by trying everything.
- **Edge case:** an unusual input, like empty or one item, where code often breaks.
- **Thinking out loud:** narrating your reasoning so the interviewer can follow and grade it.
- **Object-oriented design interview:** designing a small system as classes and methods, without running code.
- **Behavioral question:** "tell me about a time when...", answered with a real story.
- **STAR:** Situation, Task, Action, Result: a shape for telling those stories.
- **Story bank:** a handful of real stories, written and practiced before interviews.

## Going further

- Tech Interview Handbook, the "Coding interview cheatsheet" (the before, during and after checklists) and the "Behavioral interview" section, which lists common questions and how to prepare a story for each.
- Tech Interview Handbook, its page of final questions to ask your interviewer, for a longer list.
- The NeetCode 150 problems you've already solved: redo them with the six-step plan, on a timer, out loud. Practice is what makes the plan automatic.
