package app.learning.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;
import app.learning.curriculum.Curriculum;
import app.learning.progress.CourseStatus;
import app.learning.progress.ProgressService;

@WithMockUser(username = "ap")
class CourseIT extends IntegrationTest {

    @Autowired
    ProgressService progress;

    @Autowired
    Curriculum curriculum;

    @Test
    void mapDataHasEveryCourseAndArrow() throws Exception {
        long arrows = curriculum.courses().stream()
                .mapToLong(course -> course.prerequisites().size())
                .sum();
        mvc.perform(get("/map/data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groups.length()").value(6))
                .andExpect(jsonPath("$.nodes.length()").value(19))
                .andExpect(jsonPath("$.edges.length()").value((int) arrows))
                .andExpect(jsonPath("$.nodes[0].id").value("tools"))
                .andExpect(jsonPath("$.nodes[0].status").value("not-started"));
    }

    @Test
    void mapPageListsCourses() throws Exception {
        mvc.perform(get("/map"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Data structures and algorithms")))
                .andExpect(content().string(Matchers.containsString("Theory of computation")));
    }

    @Test
    void togglingALessonWithHtmxReturnsTheRowAndProgress() throws Exception {
        String html = mvc.perform(
                        post("/courses/tools/lessons/2/toggle").with(csrf()).header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(html)
                .contains("id=\"lesson-2\"")
                .contains("hx-swap-oob=\"true\"")
                .contains("<span>1</span> of <span>5</span>")
                .doesNotContain("project-item");

        var tools = curriculum.course("tools").orElseThrow();
        assertThat(progress.of(tools).status()).isEqualTo(CourseStatus.IN_PROGRESS);

        mvc.perform(post("/courses/tools/lessons/2/toggle").with(csrf()).header("HX-Request", "true"))
                .andExpect(status().isOk());
        assertThat(progress.of(tools).status()).isEqualTo(CourseStatus.NOT_STARTED);
    }

    @Test
    void finishingEveryLessonAndTheProjectMarksTheCourseDone() throws Exception {
        for (int i = 1; i <= 4; i++) {
            mvc.perform(post("/courses/tools/lessons/" + i + "/toggle").with(csrf()))
                    .andExpect(redirectedUrl("/courses/tools"));
        }
        mvc.perform(post("/courses/tools/project/toggle").with(csrf()).param("from", "today"))
                .andExpect(redirectedUrl("/"));
        assertThat(progress.of(curriculum.course("tools").orElseThrow()).status())
                .isEqualTo(CourseStatus.DONE);
        mvc.perform(get("/map/data")).andExpect(jsonPath("$.nodes[0].status").value("done"));
    }

    @Test
    void todayShowsTheNextLesson() throws Exception {
        mvc.perform(post("/courses/tools/lessons/1/toggle").with(csrf()));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("1. Tools of the trade")))
                .andExpect(content().string(Matchers.containsString("Week 2")));
    }

    @Test
    void unknownCoursesAndLessonsAre404() throws Exception {
        mvc.perform(get("/courses/not-a-course")).andExpect(status().isNotFound());
        mvc.perform(post("/courses/tools/lessons/99/toggle").with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/courses/calculus/project/toggle").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void coursePageShowsLessonsAndPrerequisites() throws Exception {
        mvc.perform(get("/courses/dsa"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Week 21")))
                .andExpect(content().string(Matchers.containsString("2. Discrete math")));
    }
}
