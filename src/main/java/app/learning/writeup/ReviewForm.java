package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** A look back at a finished project, written for yourself. */
public final class ReviewForm implements WriteupForm {

    /** Linking words for the second, third and fourth things that went well. */
    private static final List<String> MORE_THINGS = List.of("Also, ", "On top of that, ", "And ");

    private static final Map<String, String> FINISHED_SENTENCES = Map.of(
            "Yes", "I finished all of it.",
            "Mostly", "I finished most of it.",
            "Partly", "I finished part of it.",
            "Not yet", "I didn't finish it this time.");

    private final List<FormSection> sections = List.of(
            FormSection.of(
                    "The goal",
                    Question.line(
                            "module", "Which module was this project for?", "Module 3: Spring Boot", "a few words"),
                    Question.box(
                            "goal",
                            "What did you set out to build? Start with \"a\" or \"an\".",
                            "a Spring Boot app where I can check tools in and out and see what's overdue",
                            "15 to 30 words",
                            2),
                    Question.choice(
                            "finished",
                            "Did you finish what you set out to build?",
                            List.of("Yes", "Mostly", "Partly", "Not yet"))),
            FormSection.of(
                    "What went well",
                    Question.list(
                            "went_well",
                            "What went well, and why? One thing per line.",
                            "The service layer was done by Saturday noon because I drew the tables on paper first.",
                            "2 or 3 lines, 15 to 30 words each",
                            3)),
            FormSection.of(
                    "Where I got stuck",
                    Question.box(
                            "stuck_1_problem",
                            "Where did you get stuck first? Say what went wrong.",
                            "The H2 console showed no tables.",
                            "10 to 25 words",
                            2),
                    Question.box(
                            "stuck_1_fix",
                            "How did you get unstuck? Start with \"I\".",
                            "I noticed the database name in the config didn't match the one in the console, and"
                                    + " fixed it.",
                            "10 to 30 words",
                            2),
                    Question.number("stuck_1_minutes", "About how many minutes did it cost you?", "40"),
                    Question.box(
                            "stuck_2_problem",
                            "Did you get stuck a second time? Say what went wrong.",
                            "The overdue test passed on Friday and failed on Saturday.",
                            "10 to 25 words",
                            2),
                    Question.box(
                            "stuck_2_fix",
                            "How did you get unstuck that time?",
                            "I passed a fixed clock into the service instead of reading the real date.",
                            "10 to 30 words",
                            2),
                    Question.number("stuck_2_minutes", "About how many minutes did that one cost?", "25")),
            FormSection.of(
                    "What I learned",
                    Question.list(
                            "learned",
                            "What can you do now that you couldn't before? One per line, starting with \"how to\".",
                            "how to write a query method from its name, like findByReturnedAtIsNull",
                            "2 or 3 lines, 10 to 25 words each",
                            3)),
            FormSection.of(
                    "What I built on",
                    Question.list(
                            "earlier_modules",
                            "Which earlier modules did you use, and for what? One per line: the module, a comma,"
                                    + " then what you reused.",
                            "Java collections, to sort the overdue list with a Comparator",
                            "1 to 3 lines",
                            3)),
            FormSection.of(
                    "Help I used",
                    Question.box(
                            "help",
                            "Where did you get help? Note anything you didn't write yourself.",
                            "I read the Spring docs page on @Transactional. I asked Claude to explain one error"
                                    + " and wrote the fix myself.",
                            "15 to 40 words",
                            3)),
            FormSection.of(
                    "Time and effort",
                    Question.number("hours_planning", "Hours planning", "1.5"),
                    Question.number("hours_building", "Hours building", "6"),
                    Question.number("hours_debugging", "Hours debugging", "2"),
                    Question.number("hours_writing", "Hours writing it up", "1"),
                    Question.choice(
                            "difficulty",
                            "How hard was it?",
                            List.of("Too easy", "About right", "Hard but doable", "Too hard"))),
            FormSection.of(
                    "Next",
                    Question.box(
                            "next_steps",
                            "What's next? What would you add to this project, and what will you study before the"
                                    + " next module? Start with \"I'd\" or \"I'll\".",
                            "I'd add a login. Before the next module, I'll review how Spring Security checks each"
                                    + " request.",
                            "20 to 40 words",
                            3)));

    @Override
    public WriteupKind kind() {
        return WriteupKind.REVIEW;
    }

    @Override
    public String introduction() {
        return "Fill this in the day you finish, while it's fresh. It's for you, so honest beats polished.";
    }

    @Override
    public List<FormSection> sections() {
        return sections;
    }

    @Override
    public List<AssembledText> assemble(String projectName, Answers answers) {
        MarkdownDocument review = new MarkdownDocument();

        review.add("# Project review: " + projectName.strip());
        review.add(moduleLine(answers));
        review.add(goalParagraph(answers));
        review.section("What went well", wentWellParagraph(answers));
        review.section("Where I got stuck", List.of(stuckParagraph(answers, 1), stuckParagraph(answers, 2)));
        review.section("What I learned", learnedText(answers));
        review.section("What I built on", builtOnSentence(answers));
        review.section("Help I used", Wording.sentence(answers.text("help")));
        review.section("Time and effort", timeParagraph(answers));
        review.section("Next", Wording.linked("Next, ", answers.text("next_steps")));

        String whereItGoes = "Keep it in your practice log (Practice log, New entry) or as REVIEW.md in the repo.";
        return List.of(new AssembledText("Review notes", whereItGoes, review.toString()));
    }

    private static String moduleLine(Answers answers) {
        String module = Wording.withoutFullStop(answers.text("module"));
        if (module.isEmpty()) {
            return "";
        }

        return "This was my project for " + module + ".";
    }

    private static String goalParagraph(Answers answers) {
        List<String> sentences = new ArrayList<>();
        String goal = answers.text("goal");

        if (!goal.isEmpty()) {
            sentences.add(Wording.linked("I set out to build ", goal));
        }

        String finished = FINISHED_SENTENCES.getOrDefault(answers.text("finished"), "");
        sentences.add(finished);
        return joinSentences(sentences);
    }

    private static String wentWellParagraph(Answers answers) {
        List<String> sentences = new ArrayList<>();
        List<String> items = answers.lines("went_well");

        for (int index = 0; index < items.size(); index++) {
            String item = items.get(index);

            if (index == 0) {
                sentences.add(Wording.sentence(item));
            } else {
                String linkingWords = MORE_THINGS.get(Math.min(index - 1, MORE_THINGS.size() - 1));
                sentences.add(Wording.linked(linkingWords, item));
            }
        }

        return joinSentences(sentences);
    }

    private static String stuckParagraph(Answers answers, int which) {
        String problem = answers.text("stuck_" + which + "_problem");
        String fix = answers.text("stuck_" + which + "_fix");
        Optional<Double> minutes = answers.number("stuck_" + which + "_minutes");
        List<String> sentences = new ArrayList<>();

        if (which == 1) {
            sentences.add(Wording.sentence(problem));
        } else {
            sentences.add(Wording.linked("Later, ", problem));
        }

        sentences.add(Wording.linked("To get past it, ", fix));

        if (minutes.isPresent() && minutes.get() > 0) {
            sentences.add("That cost me about " + Wording.hours(minutes.get()) + " minutes.");
        }

        boolean nothingAboutBeingStuck = problem.isEmpty() && fix.isEmpty();
        if (nothingAboutBeingStuck) {
            return "";
        }

        return joinSentences(sentences);
    }

    /** "how to x" lines read as one sentence; anything else stays a list. */
    private static String learnedText(Answers answers) {
        List<String> items = answers.lines("learned");
        if (items.isEmpty()) {
            return "";
        }

        boolean allStartWithHowTo = true;
        List<String> cleaned = new ArrayList<>();

        for (String item : items) {
            String withoutStop = Wording.withoutFullStop(Wording.lowercaseStart(item));
            cleaned.add(withoutStop);

            if (!withoutStop.toLowerCase(Locale.ROOT).startsWith("how ")) {
                allStartWithHowTo = false;
            }
        }

        if (allStartWithHowTo) {
            return "I learned " + joinItems(cleaned) + ".";
        }

        List<String> asSentences = new ArrayList<>();
        for (String item : items) {
            asSentences.add(Wording.sentence(item));
        }

        return "I learned:\n\n" + MarkdownDocument.bullets(asSentences);
    }

    private static String builtOnSentence(Answers answers) {
        List<String> items = new ArrayList<>();

        for (String item : answers.lines("earlier_modules")) {
            items.add(Wording.withoutFullStop(item));
        }

        if (items.isEmpty()) {
            return "";
        }

        return "I reused earlier work: " + Wording.joinWithSemicolons(items) + ".";
    }

    private static String timeParagraph(Answers answers) {
        List<String> parts = new ArrayList<>();
        double totalHours = 0;

        Map<String, String> activityByKey = Map.of(
                "hours_planning", "planning",
                "hours_building", "building",
                "hours_debugging", "debugging",
                "hours_writing", "writing it up");

        for (String key : List.of("hours_planning", "hours_building", "hours_debugging", "hours_writing")) {
            Optional<Double> hours = answers.number(key);

            if (hours.isPresent() && hours.get() > 0) {
                parts.add(Wording.hours(hours.get()) + " " + activityByKey.get(key));
                totalHours += hours.get();
            }
        }

        List<String> sentences = new ArrayList<>();
        if (!parts.isEmpty()) {
            String hoursWord = "hours";
            if (totalHours == 1) {
                hoursWord = "hour";
            }

            String total = "It took about " + Wording.hours(totalHours) + " " + hoursWord;
            sentences.add(total + ": " + Wording.joinWithAnd(parts) + ".");
        }

        String difficulty = answers.text("difficulty");
        if (!difficulty.isEmpty()) {
            sentences.add("It felt " + difficulty.toLowerCase(Locale.ROOT) + ".");
        }

        return joinSentences(sentences);
    }

    /** Items with commas of their own are joined with semicolons, so the list still reads clearly. */
    private static String joinItems(List<String> items) {
        for (String item : items) {
            if (item.contains(",")) {
                return Wording.joinWithSemicolons(items);
            }
        }

        return Wording.joinWithAnd(items);
    }

    private static String joinSentences(List<String> sentences) {
        List<String> filled = new ArrayList<>();

        for (String sentence : sentences) {
            if (!sentence.isBlank()) {
                filled.add(sentence);
            }
        }

        return String.join(" ", filled);
    }
}
