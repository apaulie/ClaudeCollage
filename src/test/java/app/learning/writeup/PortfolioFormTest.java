package app.learning.writeup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class PortfolioFormTest {

    private final PortfolioForm form = new PortfolioForm();

    @Test
    void theCardMatchesTheSitesCards() {
        Answers answers = new Answers(Map.of(
                "status", "Built in a weekend",
                "card_description", "check tools in and out & see what's overdue",
                "tools", "Java 21, Spring Boot, H2, Thymeleaf, Maven",
                "shot_1_file", "crib.webp",
                "shot_1_alt", "Checkout form"));

        String card = form.assemble("Tool Crib Tracker", answers).get(0).text();

        assertThat(card).isEqualTo("""
                <article class="card">
                  <img
                    class="thumb"
                    src="img/shots/crib.webp"
                    width="1200"
                    height="750"
                    loading="lazy"
                    alt="Checkout form"
                  />
                  <span class="status">Built in a weekend</span>
                  <h3><a href="projects.html#tool-crib-tracker">Tool Crib Tracker</a></h3>
                  <p>
                    Check tools in and out &amp; see what's overdue.
                  </p>
                  <div class="meta">
                    <ul class="tags">
                      <li>Java 21</li>
                      <li>Spring Boot</li>
                      <li>H2</li>
                      <li>Thymeleaf</li>
                    </ul>
                  </div>
                </article>
                """);
    }

    @Test
    void theEntryHasHighlightsWithBoldTitles() {
        Answers answers = new Answers(Map.of(
                "highlight_1_title", "History the app keeps",
                "highlight_1_how", "every checkout is its own row",
                "github", "https://github.com/apaulie/tool-crib-tracker"));

        List<AssembledText> assembled = form.assemble("Tool Crib Tracker", answers);
        String entry = assembled.get(1).text();

        assertThat(entry).contains("<article class=\"project\" id=\"tool-crib-tracker\">");
        assertThat(entry).contains("<strong>History the app keeps.</strong> Every checkout is its own row.");
        assertThat(entry).contains("<a href=\"https://github.com/apaulie/tool-crib-tracker\">Source on GitHub</a>");
        assertThat(entry).doesNotContain("<div class=\"shots\">");
    }

    @Test
    void anchorsAreLowercaseWithDashes() {
        assertThat(PortfolioForm.anchorFor("  MadFlows website! ")).isEqualTo("madflows-website");
    }

    @Test
    void escapingKeepsApostrophesButNotTags() {
        assertThat(PortfolioForm.escape("what's <b> & \"x\"")).isEqualTo("what's &lt;b&gt; &amp; &quot;x&quot;");
    }
}
