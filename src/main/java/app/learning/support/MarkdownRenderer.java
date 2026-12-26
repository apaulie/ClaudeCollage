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
    private static final Pattern TOKENS = Pattern.compile(
            "(?<fence>```[\\s\\S]*?(?:```|\\z))"
                    + "|(?<code>`[^`\\n]+`)"
                    + "|(?<display>(?<!\\\\)\\$\\$(?<displayTex>[\\s\\S]+?)\\$\\$)"
                    + "|(?<inline>(?<![\\\\$])\\$(?<inlineTex>[^$\\n]+?)(?<!\\\\)\\$)");

    private static final Pattern PLACEHOLDER = Pattern.compile("MATHPLACEHOLDER(\\d+)X");

    private final Parser parser = Parser.builder().extensions(List.of(TablesExtension.create())).build();
    private final HtmlRenderer renderer = HtmlRenderer.builder()
            .extensions(List.of(TablesExtension.create()))
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    private record MathPart(String tex, boolean display) {
    }

    public String render(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        List<MathPart> math = new ArrayList<>();
        Matcher m = TOKENS.matcher(markdown);
        StringBuilder protectedText = new StringBuilder();
        while (m.find()) {
            String replacement;
            if (m.group("display") != null) {
                math.add(new MathPart(m.group("displayTex").strip(), true));
                replacement = "MATHPLACEHOLDER" + (math.size() - 1) + "X";
            } else if (m.group("inline") != null) {
                math.add(new MathPart(m.group("inlineTex").strip(), false));
                replacement = "MATHPLACEHOLDER" + (math.size() - 1) + "X";
            } else {
                replacement = m.group(); // code stays as it is
            }
            m.appendReplacement(protectedText, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(protectedText);

        String html = renderer.render(parser.parse(protectedText.toString()));
        Matcher p = PLACEHOLDER.matcher(html);
        StringBuilder out = new StringBuilder();
        while (p.find()) {
            int index = Integer.parseInt(p.group(1));
            String replacement;
            if (index < math.size()) {
                MathPart part = math.get(index);
                String css = part.display() ? "math-display" : "math-inline";
                replacement = "<span class=\"" + css + "\">" + HtmlUtils.htmlEscape(part.tex()) + "</span>";
            } else {
                replacement = p.group();
            }
            p.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        p.appendTail(out);
        return out.toString();
    }
}
