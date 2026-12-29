package app.learning.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import app.learning.IntegrationTest;
import app.learning.content.ContentLibrary;
import app.learning.content.QuestionKind;
import app.learning.content.Quiz;
import app.learning.content.QuizQuestion;
import app.learning.curriculum.Curriculum;
import app.learning.progress.ProgressService;

@WithMockUser(username = "ap")
class ReadingIT extends IntegrationTest {

    @Autowired
    ContentLibrary library;

    @Autowired
    ProgressService progress;

    @Autowired
    Curriculum curriculum;

    @Test
    void aLessonShowsItsReadingSourcesAndQuiz() throws Exception {
        mvc.perform(get("/courses/tools/lessons/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("The shell and the filesystem")))
                .andExpect(content().string(Matchers.containsString("What this reading draws on")))
                .andExpect(content().string(Matchers.containsString("Check my answers")));
    }

    @Test
    void aLessonWithoutAReadingShowsTheCourseMaterials() throws Exception {
        mvc.perform(get("/courses/networking/lessons/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("This reading isn't written yet")))
                .andExpect(content().string(Matchers.containsString("Kurose")));
    }

    @Test
    void passingTheQuizMarksTheLessonDone() throws Exception {
        Quiz quiz = library.lesson("tools", 2).orElseThrow().quiz();

        String html = mvc.perform(answers(quiz, true).header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html).contains("You passed");
        assertThat(progress.of(curriculum.course("tools").orElseThrow()).isLessonDone(2))
                .isTrue();
        assertThat(cardCount()).isZero();
    }

    @Test
    void missedQuestionsBecomeCardsOnlyOnce() throws Exception {
        Quiz quiz = library.lesson("tools", 2).orElseThrow().quiz();
        int questionCount = quiz.questions().size();

        mvc.perform(answers(quiz, false))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("right answers pass")));
        mvc.perform(answers(quiz, false)).andExpect(status().isOk());

        assertThat(cardCount()).isEqualTo(questionCount);
        assertThat(progress.of(curriculum.course("tools").orElseThrow()).isLessonDone(2))
                .isFalse();

        int attempts = jdbc.sql("select count(*) from quiz_attempt")
                .query(Integer.class)
                .single();
        assertThat(attempts).isEqualTo(2);
    }

    @Test
    void theCoursePageLinksToReadings() throws Exception {
        mvc.perform(get("/courses/tools"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("/courses/tools/lessons/4")))
                .andExpect(content().string(Matchers.containsString("4 of 6 readings written")))
                .andExpect(content().string(Matchers.containsString("Open the project space")));
    }

    @Test
    void unknownLessonsAre404() throws Exception {
        mvc.perform(get("/courses/tools/lessons/9")).andExpect(status().isNotFound());
        mvc.perform(post("/courses/networking/lessons/1/quiz").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void aCreditedLessonKeepsItsQuizAsACheck() throws Exception {
        mvc.perform(get("/courses/tools/lessons/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("The quiz is still here")))
                .andExpect(content().string(Matchers.containsString("name=\"q-")));
    }

    /** A quiz form with every answer right, or every answer wrong. */
    private static MockHttpServletRequestBuilder answers(Quiz quiz, boolean allRight) {
        MockHttpServletRequestBuilder request =
                post("/courses/tools/lessons/2/quiz").with(csrf());

        for (QuizQuestion question : quiz.questions()) {
            String field = "q-" + question.id();
            if (question.kind() == QuestionKind.SHORT) {
                String typed = allRight ? question.accept().get(0) : "not it";
                request.param(field, typed);
            } else if (allRight) {
                question.answer().forEach(index -> request.param(field, String.valueOf(index)));
            }
        }

        return request;
    }

    private int cardCount() {
        return jdbc.sql("select count(*) from flashcard").query(Integer.class).single();
    }
}
