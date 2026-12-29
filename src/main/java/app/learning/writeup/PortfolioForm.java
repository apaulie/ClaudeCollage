package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Questions for one project on samsonhq.net. The answers turn into HTML shaped exactly like the
 * site's own: a card for the Home page and an article for the Projects page.
 */
public final class PortfolioForm implements WriteupForm {

    private static final int CARD_TAG_COUNT = 4;

    private static final int HIGHLIGHT_COUNT = 4;

    private static final int SCREENSHOT_COUNT = 2;

    private final List<FormSection> sections = buildSections();

    @Override
    public WriteupKind kind() {
        return WriteupKind.PORTFOLIO;
    }

    @Override
    public String introduction() {
        return "Every box matches a spot on samsonhq.net. The bottom of the page builds the HTML for the Home"
                + " card and the Projects entry, so you can paste it straight in.";
    }

    @Override
    public List<FormSection> sections() {
        return sections;
    }

    @Override
    public List<AssembledText> assemble(String projectName, Answers answers) {
        String card = homeCard(projectName, answers);
        String entry = projectsEntry(projectName, answers);

        AssembledText cardText = new AssembledText(
                "Home page card",
                "Paste into index.html, inside the Featured projects grid, next to the other cards.",
                card);
        AssembledText entryText = new AssembledText(
                "Projects page entry",
                "Paste into projects.html with the other project articles. Then run Prettier, as the site's"
                        + " CLAUDE.md says.",
                entry);
        return List.of(cardText, entryText);
    }

    /** The project name as a page anchor, like "Tool Crib Tracker" to "tool-crib-tracker". */
    static String anchorFor(String projectName) {
        String lowercase = projectName.strip().toLowerCase(Locale.ROOT);
        String dashed = lowercase.replaceAll("[^a-z0-9]+", "-");
        return dashed.replaceAll("^-+|-+$", "");
    }

    private static List<FormSection> buildSections() {
        List<FormSection> sections = new ArrayList<>();

        sections.add(FormSection.of(
                "Home page card",
                Question.line(
                        "status",
                        "What should the status badge say? Your site has \"Running on my home server\","
                                + " \"Phase 1 built\" and \"Built for Netlify\".",
                        "Built in a weekend",
                        "2 to 5 words"),
                Question.box(
                        "card_description",
                        "What does it do for the person using it?",
                        "Check tools in and out of the crib, see who has what, and spot anything overdue at a"
                                + " glance.",
                        "20 to 30 words",
                        3)));

        sections.add(FormSection.of(
                "Projects page entry",
                Question.line(
                        "lede",
                        "What's the short line under the project name?",
                        "A tool crib tracker for small shops",
                        "3 to 7 words"),
                Question.box(
                        "problem",
                        "The problem: who has it, and why does it matter? Write it from your point of view.",
                        "In a shop, tools leave the crib on a paper sheet, and nobody can say what's out or overdue"
                                + " without walking over to check.",
                        "25 to 50 words",
                        4),
                Question.list(
                        "built",
                        "What did you build? One feature per line.",
                        "A checkout form that records who took which tool, and when.",
                        "3 or 4 lines, 10 to 20 words each",
                        4)));

        List<Question> highlights = new ArrayList<>();
        for (int number = 1; number <= HIGHLIGHT_COUNT; number++) {
            highlights.add(highlightTitleQuestion(number));
            highlights.add(highlightHowQuestion(number));
        }
        sections.add(new FormSection("Highlights", highlights));

        List<Question> screenshots = new ArrayList<>();
        screenshots.add(Question.line(
                "tools",
                "What tools did you use? Separate them with commas. The first 4 go on the Home card.",
                "Java 21, Spring Boot, H2, Thymeleaf, Maven",
                "4 to 10 tools"));
        for (int number = 1; number <= SCREENSHOT_COUNT; number++) {
            screenshots.addAll(screenshotQuestions(number));
        }
        screenshots.add(Question.line(
                "github",
                "What's the link to the code on GitHub?",
                "https://github.com/apaulie/tool-crib-tracker",
                ""));
        sections.add(new FormSection("Tools, screenshots and link", screenshots));

        return List.copyOf(sections);
    }

    private static Question highlightTitleQuestion(int number) {
        String prompt = "Highlight " + number + ": name the idea in a few words.";
        if (number == 1) {
            prompt = "Highlight 1: name the idea in a few words. Pick something that shows skill: a rule, a"
                    + " test, a safety choice.";
        }

        return Question.line("highlight_" + number + "_title", prompt, exampleHighlightTitle(number), "3 to 6 words");
    }

    private static Question highlightHowQuestion(int number) {
        return Question.box(
                "highlight_" + number + "_how",
                "Highlight " + number + ": how did you do it, in one sentence?",
                exampleHighlightHow(number),
                "20 to 35 words",
                2);
    }

    private static String exampleHighlightTitle(int number) {
        List<String> examples =
                List.of("History the app keeps", "Overdue rules with tests", "One tool, one checkout", "Simple to run");
        return examples.get(number - 1);
    }

    private static String exampleHighlightHow(int number) {
        List<String> examples = List.of(
                "Every checkout is its own row, so the app can show the full history of a tool, not just who"
                        + " has it now.",
                "The overdue check takes a fixed clock in tests, so I can prove a tool turns overdue at exactly"
                        + " the right time.",
                "A database rule stops a tool from being checked out twice, even if two people click at once.",
                "H2 runs inside the app, so anyone can try it with one command and nothing else installed.");
        return examples.get(number - 1);
    }

    private static List<Question> screenshotQuestions(int number) {
        String prefix = "shot_" + number + "_";
        String which = "Screenshot " + number;

        Question file = Question.line(
                prefix + "file", which + ": what's the file name in img/shots/?", "tool-crib-checkout.webp", "");
        Question caption = Question.line(
                prefix + "caption", which + ": what's the caption under it?", "Checking a tool out", "under 10 words");
        Question altText = Question.line(
                prefix + "alt",
                which + ": describe what's in the picture for someone who can't see it.",
                "Checkout form with a torque wrench and a person picked",
                "under 15 words");
        return List.of(file, caption, altText);
    }

    private static String homeCard(String projectName, Answers answers) {
        List<String> html = new ArrayList<>();
        String anchor = anchorFor(projectName);

        html.add("<article class=\"card\">");
        if (answers.has("shot_1_file")) {
            html.add("  <img");
            html.add("    class=\"thumb\"");
            html.add("    src=\"img/shots/" + escape(answers.text("shot_1_file")) + "\"");
            html.add("    width=\"1200\"");
            html.add("    height=\"750\"");
            html.add("    loading=\"lazy\"");
            html.add("    alt=\"" + escape(Wording.withoutFullStop(answers.text("shot_1_alt"))) + "\"");
            html.add("  />");
        }
        if (answers.has("status")) {
            html.add("  <span class=\"status\">" + escape(Wording.withoutFullStop(answers.text("status"))) + "</span>");
        }
        html.add("  <h3><a href=\"projects.html#" + anchor + "\">" + escape(projectName.strip()) + "</a></h3>");
        if (answers.has("card_description")) {
            html.add("  <p>");
            html.add("    " + escape(Wording.sentence(answers.text("card_description"))));
            html.add("  </p>");
        }

        List<String> cardTags = tools(answers);
        if (cardTags.size() > CARD_TAG_COUNT) {
            cardTags = cardTags.subList(0, CARD_TAG_COUNT);
        }
        if (!cardTags.isEmpty()) {
            html.add("  <div class=\"meta\">");
            html.addAll(tagList(cardTags, "    "));
            html.add("  </div>");
        }
        html.add("</article>");

        return String.join("\n", html) + "\n";
    }

    private static String projectsEntry(String projectName, Answers answers) {
        List<String> html = new ArrayList<>();

        html.add("<article class=\"project\" id=\"" + anchorFor(projectName) + "\">");
        if (answers.has("status")) {
            html.add("  <span class=\"status\">" + escape(Wording.withoutFullStop(answers.text("status"))) + "</span>");
        }
        html.add("  <h2>" + escape(projectName.strip()) + "</h2>");
        if (answers.has("lede")) {
            html.add("  <p class=\"lede\">" + escape(Wording.withoutFullStop(answers.text("lede"))) + "</p>");
        }
        html.addAll(screenshotFigures(answers));

        html.add("  <dl>");
        if (answers.has("problem")) {
            html.add("    <dt>The problem</dt>");
            html.add("    <dd>");
            html.add("      " + escape(Wording.sentence(answers.text("problem"))));
            html.add("    </dd>");
        }

        List<String> built = answers.lines("built");
        if (!built.isEmpty()) {
            html.add("    <dt>What I built</dt>");
            html.add("    <dd>");
            html.add("      <ul>");
            for (String feature : built) {
                html.add("        <li>" + escape(Wording.sentence(feature)) + "</li>");
            }
            html.add("      </ul>");
            html.add("    </dd>");
        }

        List<String> highlightItems = highlightItems(answers);
        if (!highlightItems.isEmpty()) {
            html.add("    <dt>Highlights</dt>");
            html.add("    <dd>");
            html.add("      <ul class=\"highlights\">");
            html.addAll(highlightItems);
            html.add("      </ul>");
            html.add("    </dd>");
        }

        List<String> tools = tools(answers);
        if (!tools.isEmpty()) {
            html.add("    <dt>Tools</dt>");
            html.add("    <dd>");
            html.addAll(tagList(tools, "      "));
            html.add("    </dd>");
        }

        if (answers.has("github")) {
            String link = escape(answers.text("github"));
            html.add("    <dt>Code</dt>");
            html.add("    <dd><a href=\"" + link + "\">Source on GitHub</a></dd>");
        }
        html.add("  </dl>");
        html.add("</article>");

        return String.join("\n", html) + "\n";
    }

    private static List<String> screenshotFigures(Answers answers) {
        List<String> html = new ArrayList<>();

        for (int number = 1; number <= SCREENSHOT_COUNT; number++) {
            String prefix = "shot_" + number + "_";

            if (!answers.has(prefix + "file")) {
                continue;
            }

            html.add("    <figure class=\"shot wide\">");
            html.add("      <img");
            html.add("        src=\"img/shots/" + escape(answers.text(prefix + "file")) + "\"");
            html.add("        width=\"1200\"");
            html.add("        height=\"750\"");
            html.add("        loading=\"lazy\"");
            html.add("        alt=\"" + escape(Wording.withoutFullStop(answers.text(prefix + "alt"))) + "\"");
            html.add("      />");
            html.add("      <figcaption>" + escape(Wording.withoutFullStop(answers.text(prefix + "caption")))
                    + "</figcaption>");
            html.add("    </figure>");
        }

        if (html.isEmpty()) {
            return html;
        }

        List<String> wrapped = new ArrayList<>();
        wrapped.add("  <div class=\"shots\">");
        wrapped.addAll(html);
        wrapped.add("  </div>");
        return wrapped;
    }

    private static List<String> highlightItems(Answers answers) {
        List<String> html = new ArrayList<>();

        for (int number = 1; number <= HIGHLIGHT_COUNT; number++) {
            String title = answers.text("highlight_" + number + "_title");
            String how = answers.text("highlight_" + number + "_how");

            if (title.isEmpty() && how.isEmpty()) {
                continue;
            }

            html.add("        <li>");
            html.add("          <strong>" + escape(Wording.sentence(title)) + "</strong> "
                    + escape(Wording.sentence(how)));
            html.add("        </li>");
        }

        return html;
    }

    private static List<String> tools(Answers answers) {
        List<String> tools = new ArrayList<>();

        for (String tool : answers.text("tools").split(",")) {
            String trimmed = Wording.withoutFullStop(tool);

            if (!trimmed.isEmpty()) {
                tools.add(trimmed);
            }
        }

        return tools;
    }

    private static List<String> tagList(List<String> tags, String indent) {
        List<String> html = new ArrayList<>();

        html.add(indent + "<ul class=\"tags\">");
        for (String tag : tags) {
            html.add(indent + "  <li>" + escape(tag) + "</li>");
        }
        html.add(indent + "</ul>");

        return html;
    }

    /**
     * Escapes only what HTML needs: ampersands, angle brackets and double quotes. Apostrophes
     * stay as they are, so the pasted HTML reads like the site's own ("what's", not "what&#39;s").
     */
    static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
