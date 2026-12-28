package app.learning.support;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Turns Markdown into safe HTML, keeping math intact for KaTeX.
 *
 * <p>Math is cut out before Markdown runs (so {@code a_1 * b_2} isn't turned into
 * italics), then put back as {@code <span class="math-inline">} or
 * {@code <span class="math-display">} with the TeX as escaped text. The browser
 * renders those spans with KaTeX. Raw HTML in the Markdown is escaped, not run.
 * Write {@code \$} for a plain dollar sign.
 */
@Component
public class MarkdownRenderer {

    // Code is matched first so math-looking text inside code is left alone.
    private static final Pattern TOKENS = Pattern.compile("(?<fence>```[\\s\\S]*?(?:```|\\z))"
            + "|(?<code>`[^`\\n]+`)"
            + "|(?<display>(?<!\\\\)\\$\\$(?<displayTex>[\\s\\S]+?)\\$\\$)"
            + "|(?<inline>(?<![\\\\$])\\$(?<inlineTex>[^$\\n]+?)(?<!\\\\)\\$)");

    private static final Pattern PLACEHOLDER = Pattern.compile("MATHPLACEHOLDER(\\d+)X");

    private final Parser parser =
            Parser.builder().extensions(List.of(TablesExtension.create())).build();
    private final HtmlRenderer renderer = HtmlRenderer.builder()
            .extensions(List.of(TablesExtension.create()))
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    public String render(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }

        List<MathPart> mathParts = new ArrayList<>();
        String markdownWithPlaceholders = cutOutMath(markdown, mathParts);
        String html = renderer.render(parser.parse(markdownWithPlaceholders));
        return putMathBack(html, mathParts);
    }

    /**
     * Renders a short piece of Markdown, such as a quiz choice, without the paragraph around it,
     * so it can sit inside a label or a list item.
     */
    public String renderInline(String markdown) {
        String html = render(markdown).strip();

        boolean isOneParagraph = html.startsWith("<p>") && html.endsWith("</p>") && html.indexOf("<p>", 1) < 0;
        if (isOneParagraph) {
            return html.substring("<p>".length(), html.length() - "</p>".length());
        }

        return html;
    }

    /** Replaces each piece of math with a placeholder and collects the math into {@code mathParts}. */
    private static String cutOutMath(String markdown, List<MathPart> mathParts) {
        Matcher tokenMatcher = TOKENS.matcher(markdown);
        StringBuilder result = new StringBuilder();

        while (tokenMatcher.find()) {
            String replacement;
            if (tokenMatcher.group("display") != null) {
                mathParts.add(new MathPart(tokenMatcher.group("displayTex").strip(), true));
                replacement = placeholderFor(mathParts.size() - 1);
            } else if (tokenMatcher.group("inline") != null) {
                mathParts.add(new MathPart(tokenMatcher.group("inlineTex").strip(), false));
                replacement = placeholderFor(mathParts.size() - 1);
            } else {
                // Code stays as it is.
                replacement = tokenMatcher.group();
            }

            tokenMatcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }

        tokenMatcher.appendTail(result);
        return result.toString();
    }

    /** Swaps each placeholder in the HTML for a span holding its math as escaped text. */
    private static String putMathBack(String html, List<MathPart> mathParts) {
        Matcher placeholderMatcher = PLACEHOLDER.matcher(html);
        StringBuilder result = new StringBuilder();

        while (placeholderMatcher.find()) {
            int index = Integer.parseInt(placeholderMatcher.group(1));

            // Text that only looks like a placeholder (typed by the user) is left alone.
            String replacement = placeholderMatcher.group();
            if (index < mathParts.size()) {
                replacement = mathSpan(mathParts.get(index));
            }

            placeholderMatcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }

        placeholderMatcher.appendTail(result);
        return result.toString();
    }

    private static String placeholderFor(int index) {
        return "MATHPLACEHOLDER" + index + "X";
    }

    private static String mathSpan(MathPart part) {
        String cssClass = "math-inline";
        if (part.display()) {
            cssClass = "math-display";
        }

        return "<span class=\"" + cssClass + "\">" + HtmlUtils.htmlEscape(part.tex()) + "</span>";
    }

    private record MathPart(String tex, boolean display) {}
}
