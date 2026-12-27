package app.learning.practice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;

@WithMockUser(username = "ap")
class PracticeIT extends IntegrationTest {

    @Test
    void anEntryIsSavedAndShownSideBySide() throws Exception {
        String today = LocalDate.now(ZoneId.of("America/Chicago")).toString();
        mvc.perform(post("/practice")
                        .with(csrf())
                        .param("title", "Induction warm-up")
                        .param("courseId", "discrete-math")
                        .param("answerMd", "Base case: $n = 1$.\n\n$$\\sum_{i=1}^n i = \\frac{n(n+1)}{2}$$")
                        .param("feedbackMd", "Step 2 skips the **inductive hypothesis**.")
                        .param("minutes", "90")
                        .param("practicedOn", today))
                .andExpect(redirectedUrlPattern("/practice/*"));

        long id = jdbc.sql("select id from practice_entry").query(Long.class).single();
        mvc.perform(get("/practice/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("<span class=\"math-inline\">n = 1</span>")))
                .andExpect(content().string(Matchers.containsString("math-display")))
                .andExpect(content().string(Matchers.containsString("<strong>inductive hypothesis</strong>")));

        mvc.perform(get("/")).andExpect(content().string(Matchers.containsString("1.5")));
        mvc.perform(get("/courses/discrete-math"))
                .andExpect(content().string(Matchers.containsString("Induction warm-up")));
    }

    @Test
    void missingFieldsShowErrors() throws Exception {
        mvc.perform(post("/practice")
                        .with(csrf())
                        .param("title", "")
                        .param("answerMd", "")
                        .param("minutes", "10")
                        .param("practicedOn", "2027-01-04"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Give the entry a title")))
                .andExpect(content().string(Matchers.containsString("Write your answer")));
        assertThat(jdbc.sql("select count(*) from practice_entry")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    @Test
    void entriesCanBeEditedAndDeleted() throws Exception {
        mvc.perform(post("/practice")
                .with(csrf())
                .param("title", "First")
                .param("answerMd", "x")
                .param("minutes", "5")
                .param("practicedOn", "2027-01-04"));
        long id = jdbc.sql("select id from practice_entry").query(Long.class).single();

        mvc.perform(post("/practice/" + id)
                        .with(csrf())
                        .param("title", "Renamed")
                        .param("answerMd", "y")
                        .param("minutes", "5")
                        .param("practicedOn", "2027-01-04"))
                .andExpect(redirectedUrlPattern("/practice/*"));
        mvc.perform(get("/practice")).andExpect(content().string(Matchers.containsString("Renamed")));

        mvc.perform(post("/practice/" + id + "/delete").with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(get("/practice/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void previewRendersMarkdownAndMath() throws Exception {
        mvc.perform(post("/preview")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("field", "answerMd")
                        .param("answerMd", "*hi* $x^2$"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("<em>hi</em>")))
                .andExpect(content().string(Matchers.containsString("<span class=\"math-inline\">x^2</span>")));
    }

    @Test
    void unknownCourseIsRejected() throws Exception {
        mvc.perform(post("/practice")
                        .with(csrf())
                        .param("title", "t")
                        .param("answerMd", "a")
                        .param("courseId", "nope")
                        .param("minutes", "1")
                        .param("practicedOn", "2027-01-04"))
                .andExpect(status().isBadRequest());
    }
}
