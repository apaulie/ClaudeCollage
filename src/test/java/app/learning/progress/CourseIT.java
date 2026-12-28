package app.learning.progress;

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
                .andExpect(jsonPath("$.nodes[0].status").value("in-progress"));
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
        String html = mvc.perform(post("/courses/discrete-math/lessons/2/toggle")
                        .with(csrf())
                        .header("HX-Request", "true"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(html)
                .contains("id=\"lesson-2\"")
                .contains("hx-swap-oob=\"true\"")
                .contains("<span>1</span> of <span>20</span>")
                .doesNotContain("project-item");

        var discreteMath = curriculum.course("discrete-math").orElseThrow();
        assertThat(progress.of(discreteMath).status()).isEqualTo(CourseStatus.IN_PROGRESS);

        mvc.perform(post("/courses/discrete-math/lessons/2/toggle").with(csrf()).header("HX-Request", "true"))
                .andExpect(status().isOk());
        assertThat(progress.of(discreteMath).status()).isEqualTo(CourseStatus.NOT_STARTED);
    }

    @Test
    void creditedItemsCountAsDoneAndShowTheirEvidence() throws Exception {
        var tools = curriculum.course("tools").orElseThrow();
        assertThat(progress.of(tools).done()).isEqualTo(3);
        assertThat(progress.of(tools).status()).isEqualTo(CourseStatus.IN_PROGRESS);

        mvc.perform(get("/courses/tools"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("<span class=\"badge\">Credit</span>")))
                .andExpect(content().string(Matchers.containsString("Ten pull requests reviewed and merged")));

        mvc.perform(get("/courses/networking")).andExpect(content().string(Matchers.containsString("Partly done")));

        mvc.perform(get("/courses/capstone"))
                .andExpect(content().string(Matchers.containsString("self-hosted on the HP 8300")));
        assertThat(progress.of(curriculum.course("capstone").orElseThrow()).status())
                .isEqualTo(CourseStatus.DONE);
    }

    @Test
    void finishingTheRestOfACourseMarksItDone() throws Exception {
        for (int lesson : new int[] {2, 3}) {
            mvc.perform(post("/courses/tools/lessons/" + lesson + "/toggle").with(csrf()))
                    .andExpect(redirectedUrl("/courses/tools"));
        }

        assertThat(progress.of(curriculum.course("tools").orElseThrow()).status())
                .isEqualTo(CourseStatus.DONE);
        mvc.perform(get("/map/data")).andExpect(jsonPath("$.nodes[0].status").value("done"));
        mvc.perform(post("/courses/discrete-math/project/toggle").with(csrf()).param("from", "today"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void todayShowsTheNextLesson() throws Exception {
        mvc.perform(post("/courses/tools/lessons/1/toggle").with(csrf()));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("1. Tools of the trade")))
                .andExpect(content().string(Matchers.containsString("Shell scripting and data wrangling")));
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
                .andExpect(content().string(Matchers.containsString("NP-completeness and what to do about it")))
                .andExpect(content().string(Matchers.containsString("2. Discrete math")));
    }
}
