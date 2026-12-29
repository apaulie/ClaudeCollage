package app.learning.writeup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ReadmeFormTest {

    private final ReadmeForm form = new ReadmeForm();

    @Test
    void answersLandUnderTheRightHeadings() {
        Answers answers = new Answers(Map.of(
                "summary", "a small web app that shows which tools are checked out",
                "problem", "Tools leave the crib on a paper sheet",
                "features", "- check a tool out\n\n2. Check it back in.",
                "requirements", "Java 21.",
                "run_steps", "./mvnw spring-boot:run\nopen http://localhost:8080",
                "tech", "Spring Boot: It gives me a web server\nH2",
                "decision_1", "I chose H2 because it runs inside the app",
                "would_change", "I'd add a login",
                "screenshots", "Checkout form\nOverdue list"));

        String readme = form.assemble("Tool Crib Tracker", answers).get(0).text();

        assertThat(readme).isEqualTo("""
                # Tool Crib Tracker

                A small web app that shows which tools are checked out.

                ## The problem

                Tools leave the crib on a paper sheet.

                ## What it does

                - Check a tool out.
                - Check it back in.

                ## How to run it

                Before you start, install Java 21.

                1. `./mvnw spring-boot:run`
                2. Open http://localhost:8080

                ## Built with

                - **Spring Boot**: it gives me a web server.
                - **H2**

                ## Design decisions

                I chose H2 because it runs inside the app.

                ## What I'd change next

                With one more weekend, I'd add a login.

                ## Screenshots

                ![Checkout form](docs/screenshot-1.png)

                ![Overdue list](docs/screenshot-2.png)
                """);
    }

    @Test
    void emptySectionsAreLeftOut() {
        String readme =
                form.assemble("Tool Crib Tracker", Answers.none()).get(0).text();

        assertThat(readme).isEqualTo("# Tool Crib Tracker\n");
    }

    @Test
    void everyFormHasUniqueQuestionKeysAndAnExampleOrChoices() {
        for (WriteupForm anyForm : List.of(new ReadmeForm(), new ReviewForm(), new PortfolioForm())) {
            Set<String> keys = new HashSet<>();

            for (Question question : anyForm.questions()) {
                assertThat(keys.add(question.key())).as(question.key()).isTrue();
                boolean hasHelp =
                        !question.example().isEmpty() || !question.choices().isEmpty();
                assertThat(hasHelp).as(question.key()).isTrue();
            }
        }
    }
}
