package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Questions that map one to one onto the headings of a project README. */
public final class ReadmeForm implements WriteupForm {

    /** First words that mark a run step as a command to type, so it gets code formatting. */
    private static final Set<String> COMMAND_WORDS = Set.of(
            "git",
            "cd",
            "mvn",
            "./mvnw",
            "java",
            "docker",
            "npm",
            "npx",
            "node",
            "python",
            "python3",
            "pip",
            "gradle",
            "./gradlew",
            "make",
            "curl",
            "sudo",
            "cp",
            "export");

    private final List<FormSection> sections = List.of(
            FormSection.of(
                    "Summary",
                    Question.box(
                            "summary",
                            "What is it, in one sentence? Say what it is and who it's for.",
                            "A small web app that shows which tools are checked out of the tool crib and who has them.",
                            "15 to 25 words",
                            2)),
            FormSection.of(
                    "The problem",
                    Question.box(
                            "problem",
                            "What real problem does it solve, and for whom? Describe how things work without your app.",
                            "Tools leave the crib on a paper sign-out sheet. Nobody can tell what's out or overdue"
                                    + " without walking over to read it, so tools go missing for weeks.",
                            "40 to 60 words",
                            4)),
            FormSection.of(
                    "What it does",
                    Question.list(
                            "features",
                            "What can someone do with it? One thing per line, each starting with a verb.",
                            "Check a tool out to a person.",
                            "3 to 5 lines, 5 to 12 words each",
                            5)),
            FormSection.of(
                    "How to run it",
                    Question.line(
                            "requirements",
                            "What needs to be installed before someone can run it?",
                            "Java 21",
                            "a few words"),
                    Question.list(
                            "run_steps",
                            "What would they type or click, from download to seeing it work? One step per line.",
                            "./mvnw spring-boot:run",
                            "3 to 6 steps",
                            5)),
            FormSection.of(
                    "Built with",
                    Question.list(
                            "tech",
                            "What did you build it with, and why? One tool per line: the tool, a colon, then why.",
                            "Spring Boot: it gives me a web server and database access with very little setup.",
                            "3 to 6 lines, one sentence each",
                            5)),
            FormSection.of(
                    "Design decisions",
                    Question.box(
                            "decision_1",
                            "Name a choice you made on purpose. Try: I chose ___ instead of ___ because ___.",
                            "I kept checkouts in their own table instead of a column on the tool, because then I"
                                    + " keep a history of every checkout, not just the latest one.",
                            "25 to 50 words",
                            3),
                    Question.box(
                            "decision_2",
                            "Name a second choice you made on purpose, and why.",
                            "I used H2 instead of PostgreSQL because it runs inside the app, so there's nothing"
                                    + " extra to install.",
                            "25 to 50 words",
                            3),
                    Question.box(
                            "decision_3",
                            "A third one, if you have it.",
                            "I wrote the overdue check as its own service method so I could test it without a"
                                    + " browser.",
                            "25 to 50 words",
                            3)),
            FormSection.of(
                    "What I'd change next",
                    Question.box(
                            "would_change",
                            "If you had one more weekend, what would you add or fix first, and why? Start with \"I'd\".",
                            "I'd add a login so only crib attendants can check tools back in, and email a reminder"
                                    + " when a tool is a day overdue.",
                            "30 to 50 words",
                            3)),
            FormSection.of(
                    "Screenshots",
                    Question.list(
                            "screenshots",
                            "What will your screenshots show? One short caption per line. Use made-up data only.",
                            "Checkout form with a tool and a person picked.",
                            "2 to 4 lines, under 10 words each",
                            4)));

    @Override
    public WriteupKind kind() {
        return WriteupKind.README;
    }

    @Override
    public String introduction() {
        return "Each box is one part of the README. Answer in your own words; the box at the bottom puts"
                + " them together under the right headings.";
    }

    @Override
    public List<FormSection> sections() {
        return sections;
    }

    @Override
    public List<AssembledText> assemble(String projectName, Answers answers) {
        MarkdownDocument readme = new MarkdownDocument();

        readme.add("# " + projectName.strip());
        readme.add(Wording.sentence(answers.text("summary")));
        readme.section("The problem", Wording.sentence(answers.text("problem")));
        readme.section("What it does", MarkdownDocument.bullets(sentences(answers.lines("features"))));
        readme.section("How to run it", List.of(requirementsLine(answers), runSteps(answers)));
        readme.section("Built with", MarkdownDocument.bullets(techLines(answers)));
        readme.section("Design decisions", designDecisions(answers));
        readme.section("What I'd change next", Wording.linked("With one more weekend, ", answers.text("would_change")));
        readme.section("Screenshots", screenshotLines(answers));

        String whereItGoes = "Paste into README.md at the top of the project's repo. Save your pictures as"
                + " docs/screenshot-1.png, docs/screenshot-2.png and so on.";
        return List.of(new AssembledText("README.md", whereItGoes, readme.toString()));
    }

    private static List<String> sentences(List<String> items) {
        List<String> asSentences = new ArrayList<>();

        for (String item : items) {
            asSentences.add(Wording.sentence(item));
        }

        return asSentences;
    }

    private static String requirementsLine(Answers answers) {
        String requirements = Wording.withoutFullStop(answers.text("requirements"));
        if (requirements.isEmpty()) {
            return "";
        }

        return "Before you start, install " + requirements + ".";
    }

    private static String runSteps(Answers answers) {
        List<String> numberedSteps = new ArrayList<>();
        int stepNumber = 1;

        for (String step : answers.lines("run_steps")) {
            numberedSteps.add(stepNumber + ". " + formatStep(step));
            stepNumber++;
        }

        return String.join("\n", numberedSteps);
    }

    /** A step that starts with a command word is something to type, so it goes in backticks. */
    private static String formatStep(String step) {
        String[] words = step.split("\\s+");
        String firstWord = words[0];
        String lastWord = words[words.length - 1];

        boolean isCommand = COMMAND_WORDS.contains(firstWord) && !step.contains("`");
        if (isCommand) {
            return "`" + step + "`";
        }

        // A full stop right after a web address would read as part of it.
        boolean endsWithWebAddress = lastWord.contains("://");
        if (endsWithWebAddress) {
            return Character.toUpperCase(step.charAt(0)) + step.substring(1);
        }

        return Wording.sentence(step);
    }

    /** "Spring Boot: it gives me..." becomes "**Spring Boot**: it gives me...". */
    private static List<String> techLines(Answers answers) {
        List<String> lines = new ArrayList<>();

        for (String line : answers.lines("tech")) {
            int colon = line.indexOf(':');
            boolean hasToolAndReason = colon > 0 && colon < line.length() - 1;

            if (hasToolAndReason) {
                String tool = line.substring(0, colon).strip();
                String reason = Wording.sentence(line.substring(colon + 1));
                lines.add("**" + tool + "**: " + Wording.lowercaseStart(reason));
            } else {
                lines.add("**" + Wording.withoutFullStop(line) + "**");
            }
        }

        return lines;
    }

    private static List<String> designDecisions(Answers answers) {
        List<String> decisions = new ArrayList<>();

        for (String key : List.of("decision_1", "decision_2", "decision_3")) {
            decisions.add(Wording.sentence(answers.text(key)));
        }

        return decisions;
    }

    private static String screenshotLines(Answers answers) {
        List<String> images = new ArrayList<>();
        int pictureNumber = 1;

        for (String caption : answers.lines("screenshots")) {
            String altText = Wording.withoutFullStop(caption).replace("]", ")").replace("[", "(");
            images.add("![" + altText + "](docs/screenshot-" + pictureNumber + ".png)");
            pictureNumber++;
        }

        return String.join("\n\n", images);
    }
}
