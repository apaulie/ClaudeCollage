package app.learning.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;
import app.learning.review.Flashcard;
import app.learning.review.FlashcardRepository;
import app.learning.review.fsrs.CardState;

@WithMockUser(username = "ap")
class ReviewIT extends IntegrationTest {

    @Autowired
    FlashcardRepository cards;

    @Test
    void aNewCardIsDueAndCanBeReviewed() throws Exception {
        mvc.perform(post("/cards")
                        .with(csrf())
                        .param("courseId", "discrete-math")
                        .param("front", "What is $\\binom{4}{2}$?")
                        .param("back", "6"))
                .andExpect(redirectedUrl("/cards?course=discrete-math"));

        Flashcard card = cards.findAll(null).getFirst();
        assertThat(card.schedule().state()).isEqualTo(CardState.LEARNING);

        mvc.perform(get("/review"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("math-inline")))
                .andExpect(content().string(Matchers.containsString("Show answer")));

        mvc.perform(get("/review/" + card.id() + "/answer").header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Again")))
                .andExpect(content().string(Matchers.containsString("10m")));

        Instant before = Instant.now();
        mvc.perform(post("/review/" + card.id())
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("rating", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nothing to review")))
                .andExpect(content().string(Matchers.containsString("review-strip")));

        Flashcard after = cards.findById(card.id()).orElseThrow();
        assertThat(after.schedule().step()).isEqualTo(1);
        assertThat(Duration.between(before, after.schedule().due()))
                .isBetween(Duration.ofMinutes(9), Duration.ofMinutes(11));
        assertThat(jdbc.sql("select count(*) from review_log")
                        .query(Integer.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    void cardsCanBeEditedAndDeleted() throws Exception {
        mvc.perform(post("/cards").with(csrf()).param("front", "Q").param("back", "A"));
        long id = cards.findAll(null).getFirst().id();

        mvc.perform(post("/cards/" + id).with(csrf()).param("front", "Q2").param("back", "A2"))
                .andExpect(redirectedUrl("/cards"));
        assertThat(cards.findById(id).orElseThrow().front()).isEqualTo("Q2");

        mvc.perform(post("/cards/" + id + "/delete").with(csrf())).andExpect(redirectedUrl("/cards"));
        assertThat(cards.findById(id)).isEmpty();
    }

    @Test
    void emptyCardsAreRejected() throws Exception {
        mvc.perform(post("/cards").with(csrf()).param("front", " ").param("back", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Write the question")));
        assertThat(cards.countAll()).isZero();
    }

    @Test
    void reviewPageWithNoCards() throws Exception {
        mvc.perform(get("/review"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Nothing to review")));
    }
}
