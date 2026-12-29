package app.learning.writeup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ReviewFormTest {

    private final ReviewForm form = new ReviewForm();

    @Test
    void answersBecomeParagraphsWithLinkingWords() {
        Answers answers = new Answers(Map.ofEntries(
                Map.entry("module", "Module 3: Spring Boot"),
                Map.entry("goal", "A Spring Boot app for the tool crib"),
                Map.entry("finished", "Mostly"),
                Map.entry("went_well", "The service layer was quick\nthe tests caught a bug\nDocker just worked"),
                Map.entry("stuck_1_problem", "The H2 console showed no tables"),
                Map.entry("stuck_1_fix", "I fixed the database name"),
                Map.entry("stuck_1_minutes", "40"),
                Map.entry("learned", "How to write a query method\nhow to use a fixed clock in tests."),
                Map.entry("earlier_modules", "Java collections, to sort the list\nGit, to branch"),
                Map.entry("hours_building", "6"),
                Map.entry("hours_debugging", "1.5"),
                Map.entry("difficulty", "About right"),
                Map.entry("next_steps", "I'd add a login")));

        String review = form.assemble("Tool Crib Tracker", answers).get(0).text();

        assertThat(review).isEqualTo("""
                # Project review: Tool Crib Tracker

                This was my project for Module 3: Spring Boot.

                I set out to build a Spring Boot app for the tool crib. I finished most of it.

                ## What went well

                The service layer was quick. Also, the tests caught a bug. Docker just worked.

                ## Where I got stuck

                The H2 console showed no tables. To get past it, I fixed the database name. That cost me about 40 minutes.

                ## What I learned

                I learned how to write a query method and how to use a fixed clock in tests.

                ## What I built on

                I reused earlier work: Java collections, to sort the list; and Git, to branch.

                ## Time and effort

                It took about 7.5 hours: 6 building and 1.5 debugging. It felt about right.

                ## Next

                Next, I'd add a login.
                """);
    }

    @Test
    void learnedItemsWithCommasAreJoinedWithSemicolons() {
        Answers answers = new Answers(
                Map.of("learned", "how to name a query method, like findByReturnedAtIsNull\nhow to use a fixed clock"));

        String review = form.assemble("Tool Crib Tracker", answers).get(0).text();

        assertThat(review)
                .contains(
                        "I learned how to name a query method, like findByReturnedAtIsNull; and how to use a fixed clock.");
    }
}
