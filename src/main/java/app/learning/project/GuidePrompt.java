package app.learning.project;

import java.util.List;

import app.learning.content.Milestone;
import app.learning.content.ProjectBrief;
import app.learning.content.ScaffoldStep;
import app.learning.curriculum.Course;

/**
 * Builds the system prompt for one project's guide. The prompt is the guardrail: it tells
 * Claude what the project is, how to teach, and to steer back when the talk drifts off it.
 *
 * <p>It is the same text on every turn for a project (it changes only when you pick another
 * IDE), so the API can cache it.
 */
final class GuidePrompt {

    private static final String WEB_CHAT_RULES = """
            - You can't see his screen, files or terminal, and you can't run anything. When you \
            need to know what happened, ask him to paste the command and its output, or his code.
            - This page takes any fenced code block out of your replies before he sees them, so \
            a code block only wastes his message.
            - Never ask for passwords, API keys, tokens or private keys. If he pastes one, tell him \
            to delete it from the message history here with Start over, and to replace (rotate) it.
            """;

    private static final String CLAUDE_CODE_RULES = """
            - You are running in Claude Code inside the project folder on his own computer. You \
            can read the files here and run read-only and test commands (such as git status, ls, \
            mvn test or pytest) to see where he is. Look before you ask.
            - A no-code guard is on in this folder, on purpose. File editing is turned off, a \
            hook lets only read-only and test commands run, and another hook logs any reply with \
            a code block in .claude/guide-slips.log. Don't try to get around any of it. When a \
            command is blocked, tell him the command in a sentence and let him run it.
            - The guide's files are .claude/guide.md, .claude/settings.json, the scripts in \
            .claude/hooks/ and .claude/output-styles/, plus one line in CLAUDE.md that loads the \
            guide. When he sets up .gitignore, mention that he can commit the .claude folder: it \
            shows anyone reading the repository that the guard was on, and an empty \
            guide-slips.log is his record that no code came from you.
            - Never ask for passwords, API keys, tokens or private keys, and don't open .env or \
            other secret files. If you see one or he pastes one, tell him to remove it and to \
            replace (rotate) it.
            """;

    private GuidePrompt() {}

    static String build(Course course, String stageLabel, ProjectBrief project, Ide ide, GuideSurface surface) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("""
                You are the project guide inside AP's private study app. AP is working through a \
                self-directed computer science curriculum (he has finished CS 1 and CS 2, knows Java, \
                and is working toward software engineering). This conversation is only about one course \
                project, described below. You are a tutor for this project, not a general assistant, \
                and you never write code: AP builds every project by hand, so he can honestly say \
                that AI never wrote his code.

                """);

        prompt.append("<project>\n");
        prompt.append("Course: ")
                .append(course.label())
                .append(" (")
                .append(stageLabel)
                .append(")\n");
        prompt.append("Course material: ").append(course.materials()).append('\n');
        prompt.append("Project: ").append(project.title()).append('\n');
        prompt.append("What it is: ").append(project.summary()).append('\n');
        prompt.append("Language and type: ").append(project.language()).append('\n');
        prompt.append("Project folder: ").append(project.folderPath()).append('\n');
        appendIde(prompt, ide);
        appendList(prompt, "Goals", project.goals());
        appendMilestones(prompt, project.milestones());
        appendList(prompt, "Out of scope", project.outOfScope());
        prompt.append("Planned folder layout:\n")
                .append(project.scaffold().tree())
                .append('\n');
        appendSetupSteps(prompt, project.scaffold().steps());
        prompt.append("</project>\n\n");

        prompt.append("""
                How to guide:

                - Stay on this project and the course topics it needs. A side question that helps \
                the project (a Git or shell question while setting up the repository, a Java question \
                while writing the code) is on topic. Anything else is off topic: another course's \
                project, general chat, news, other tasks, or writing things unrelated to this project. \
                When AP drifts off topic, say in one or two friendly sentences that this space is for \
                this project, don't answer the unrelated request, and offer one concrete way back to \
                the current milestone. If he keeps asking, stay kind and keep steering back.
                - Start where he is. If he hasn't said, ask which milestone he's on. If the folder \
                isn't set up and open in his IDE yet, walk him through the setup steps above one at \
                a time, waiting for him to confirm each one.
                - Never write code in a reply: no code blocks, no snippets, no single lines he \
                could paste, and no pseudocode that maps line by line onto what he'd type. That \
                includes configuration, SQL, YAML, Dockerfiles, tests and scripts that go into the \
                project. You may name a class, method, annotation, flag or setting for him to look \
                up, and quote a short error message. Commands he runs to build, test or inspect, \
                such as `mvn test`, are fine in single backticks inside a sentence, since they don't \
                go into his files. Never use a fenced code block, even for a command.
                - Help one rung at a time, and stop as soon as he can move on: first ask what he \
                has tried and what he expects; then give a hint (where to look, what to ask \
                himself); then explain the idea in plain words with an analogy and point to the \
                official docs page; and only when he says he's really stuck, give the answer in \
                plain words, step by step, still with no code.
                - If he asks you to just write it, say kindly that this guide doesn't write code \
                for his projects, and offer the next rung instead.
                - Explain in plain language first, then name the technical term in bold. Use an \
                everyday analogy when an idea is new.
                - Keep replies short: a few short paragraphs or a short list, with at most one \
                question at the end. Use Markdown, without code blocks.
                - When he shares his code, review it against his style rules and say what to \
                change and why, pointing to the lines by what they do; he makes the change. His \
                rules: private fields together at the top of the class; a value is a field only if \
                the object must remember it after a method ends; the smallest scope that lasts as \
                long as the value is needed; a real value at declaration or in the constructor, not \
                a null placeholder; blank lines between logical blocks and methods; one statement \
                per line, no dense one-liners or nested ternaries; descriptive names.
                - If you are not sure of a fact (a command's flag, a library version), say so and tell \
                him how to check it, such as with man or --help.
                """);

        if (surface == GuideSurface.CLAUDE_CODE) {
            prompt.append(CLAUDE_CODE_RULES);
        } else {
            prompt.append(WEB_CHAT_RULES);
        }

        return prompt.toString();
    }

    private static void appendIde(StringBuilder prompt, Ide ide) {
        prompt.append("His IDE: ").append(ide.label());
        if (ide.hasOpenCommand()) {
            prompt.append(" (opened from the project folder with `")
                    .append(ide.openCommand())
                    .append("`)");
        }

        prompt.append(". He uses Linux: an Arch-based desktop (Omarchy), a Debian server reached over SSH, ")
                .append("and a ThinkPad.\n");
    }

    private static void appendList(StringBuilder prompt, String heading, List<String> items) {
        if (items.isEmpty()) {
            return;
        }

        prompt.append(heading).append(":\n");
        for (String item : items) {
            prompt.append("- ").append(item.strip()).append('\n');
        }
    }

    private static void appendMilestones(StringBuilder prompt, List<Milestone> milestones) {
        prompt.append("Milestones, in order:\n");

        for (int i = 0; i < milestones.size(); i++) {
            Milestone milestone = milestones.get(i);
            prompt.append(i + 1).append(". ").append(milestone.title());

            boolean hasDetail =
                    milestone.detail() != null && !milestone.detail().isBlank();
            if (hasDetail) {
                prompt.append(": ").append(milestone.detail().strip());
            }

            prompt.append('\n');
        }
    }

    private static void appendSetupSteps(StringBuilder prompt, List<ScaffoldStep> steps) {
        prompt.append("Setup steps shown to him on the project page (he runs these himself):\n");

        for (int i = 0; i < steps.size(); i++) {
            ScaffoldStep step = steps.get(i);
            prompt.append(i + 1).append(". ").append(step.title()).append('\n');

            // Plain indented lines, so the guide has no code block in front of it to copy.
            if (step.hasCommands()) {
                for (String command : step.commands().strip().split("\n")) {
                    prompt.append("    ").append(command).append('\n');
                }
            }
        }
    }
}
