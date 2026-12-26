package app.learning.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MarkdownRendererTest {

    private final MarkdownRenderer md = new MarkdownRenderer();

    @Test
    void rendersMarkdown() {
        assertThat(md.render("**bold** and a [link](https://example.org)"))
                .contains("<strong>bold</strong>")
                .contains("href=\"https://example.org\">link</a>");
    }

    @Test
    void keepsMathAwayFromMarkdown() {
        String html = md.render("Let $a_1 * b_2 * c_3$ be small.");
        assertThat(html).contains("<span class=\"math-inline\">a_1 * b_2 * c_3</span>");
        assertThat(html).doesNotContain("<em>");
    }

    @Test
    void displayMath() {
        assertThat(md.render("$$\n\\sum_{i=1}^n i = \\frac{n(n+1)}{2}\n$$"))
                .contains("<span class=\"math-display\">\\sum_{i=1}^n i = \\frac{n(n+1)}{2}</span>");
    }

    @Test
    void escapesRawHtmlInsideAndOutsideMath() {
        String html = md.render("<script>alert(1)</script> and $<img src=x onerror=alert(1)>$");
        assertThat(html).doesNotContain("<script>").doesNotContain("<img");
        assertThat(html).contains("&lt;script&gt;").contains("&lt;img src=x onerror=alert(1)&gt;");
    }

    @Test
    void dropsJavascriptLinks() {
        assertThat(md.render("[click](javascript:alert(1))")).doesNotContain("javascript:");
    }

    @Test
    void leavesDollarSignsInCodeAndEscapedDollarsAlone() {
        String html = md.render("`echo $HOME $PATH` costs \\$5 and \\$10");
        assertThat(html).contains("<code>echo $HOME $PATH</code>");
        assertThat(html).doesNotContain("math-inline");
        assertThat(html).contains("$5 and $10");
    }

    @Test
    void emptyInputGivesEmptyOutput() {
        assertThat(md.render(null)).isEmpty();
        assertThat(md.render("   ")).isEmpty();
    }
}
