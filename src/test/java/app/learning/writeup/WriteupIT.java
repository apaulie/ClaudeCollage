package app.learning.writeup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;

@WithMockUser(username = "ap")
class WriteupIT extends IntegrationTest {

    @Test
    void aWriteupSavesAnswersAndBuildsTheReadme() throws Exception {
        long id = startWriteup("Tool Crib Tracker", "tools");

        mvc.perform(get("/writeups/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("0 of 11 questions answered")));

        mvc.perform(post("/writeups/" + id + "/readme")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("q.summary", "a small app for the tool crib")
                        .param("q.features", "check a tool out\ncheck it back in")
                        .param("q.not_a_question", "ignored"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Saved at")))
                .andExpect(content().string(Matchers.containsString("# Tool Crib Tracker")))
                .andExpect(content().string(Matchers.containsString("- Check it back in.")));

        mvc.perform(get("/writeups/" + id + "/readme"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("a small app for the tool crib")))
                .andExpect(content().string(Matchers.containsString("Example")));

        mvc.perform(get("/writeups/" + id))
                .andExpect(content().string(Matchers.containsString("2 of 11 questions answered")));

        int storedQuestions = jdbc.sql("select count(*) from writeup_answer")
                .query(Integer.class)
                .single();
        assertThat(storedQuestions).isEqualTo(2);
    }

    @Test
    void savingWithoutJavaScriptRedirectsBackToTheForm() throws Exception {
        long id = startWriteup("Tool Crib Tracker", "");

        mvc.perform(post("/writeups/" + id + "/review").with(csrf()).param("q.finished", "Yes"))
                .andExpect(redirectedUrl("/writeups/" + id + "/review#assembled"));

        mvc.perform(get("/writeups/" + id + "/review"))
                .andExpect(content().string(Matchers.containsString("I finished all of it.")));
    }

    @Test
    void thePortfolioFormBuildsEscapedHtml() throws Exception {
        long id = startWriteup("Crib <Tracker>", "");

        mvc.perform(post("/writeups/" + id + "/portfolio")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("q.lede", "A tool crib tracker"))
                .andExpect(
                        content().string(Matchers.containsString("&lt;h2&gt;Crib &amp;lt;Tracker&amp;gt;&lt;/h2&gt;")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("<Tracker>"))));
    }

    @Test
    void aProjectNameIsRequired() throws Exception {
        mvc.perform(post("/writeups").with(csrf()).param("projectName", " "))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Give the project a name")));
    }

    @Test
    void unknownFormsAndWriteupsAreNotFound() throws Exception {
        long id = startWriteup("Tool Crib Tracker", "");

        mvc.perform(get("/writeups/" + id + "/essay")).andExpect(status().isNotFound());
        mvc.perform(get("/writeups/999")).andExpect(status().isNotFound());
    }

    @Test
    void aWriteupCanBeRenamedAndDeleted() throws Exception {
        long id = startWriteup("Tool Crib", "");
        mvc.perform(post("/writeups/" + id + "/readme").with(csrf()).param("q.summary", "x"));

        mvc.perform(post("/writeups/" + id + "/rename").with(csrf()).param("projectName", "Tool Crib Tracker"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/writeups")).andExpect(content().string(Matchers.containsString("Tool Crib Tracker")));

        mvc.perform(post("/writeups/" + id + "/delete").with(csrf())).andExpect(redirectedUrl("/writeups"));
        mvc.perform(get("/writeups/" + id)).andExpect(status().isNotFound());

        int answersLeft = jdbc.sql("select count(*) from writeup_answer")
                .query(Integer.class)
                .single();
        assertThat(answersLeft).isZero();
    }

    @Test
    void theProjectPageLinksToWriteups() throws Exception {
        mvc.perform(get("/courses/tools/project"))
                .andExpect(content().string(Matchers.containsString("/writeups?course=tools")));
    }

    private long startWriteup(String projectName, String courseId) throws Exception {
        mvc.perform(post("/writeups")
                        .with(csrf())
                        .param("projectName", projectName)
                        .param("courseId", courseId))
                .andExpect(redirectedUrlPattern("/writeups/*"));

        return jdbc.sql("select max(id) from writeup").query(Long.class).single();
    }
}
