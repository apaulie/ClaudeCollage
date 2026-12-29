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
                .andExpect(
                        jsonPath("$.nodes.length()").value(curriculum.courses().size()))
                .andExpect(jsonPath("$.edges.length()").value((int) arrows))
                .andExpect(jsonPath("$.nodes[0].id").value("dsa"))
                .andExpect(jsonPath("$.nodes[1].id").value("tools"))
                .andExpect(jsonPath("$.nodes[1].status").value("in-progress"));
    }

    @Test
    void mapPageListsCourses() throws Exception {
        mvc.perform(get("/map"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Interview core")))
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
        assertThat(progress.of(tools).done()).isEqualTo(2);
        assertThat(progress.of(tools).status()).isEqualTo(CourseStatus.IN_PROGRESS);

        mvc.perform(get("/courses/tools"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("<span class=\"badge\">Credit</span>")))
                .andExpect(content().string(Matchers.containsString("Ten pull requests reviewed and merged")));

        mvc.perform(get("/courses/networking")).andExpect(content().string(Matchers.containsString("Partly done")));

        mvc.perform(get("/courses/os"))
                .andExpect(content().string(Matchers.containsString("Debian 13 on the HP 8300")));
    }

    @Test
    void finishingTheRestOfACourseMarksItDone() throws Exception {
        for (int lesson : new int[] {2, 3, 5, 6}) {
            mvc.perform(post("/courses/tools/lessons/" + lesson + "/toggle").with(csrf()))
                    .andExpect(redirectedUrl("/courses/tools"));
        }

        mvc.perform(post("/courses/tools/project/toggle").with(csrf()));

        assertThat(progress.of(curriculum.course("tools").orElseThrow()).status())
                .isEqualTo(CourseStatus.DONE);
        mvc.perform(get("/map/data")).andExpect(jsonPath("$.nodes[1].status").value("done"));
        mvc.perform(post("/courses/discrete-math/project/toggle").with(csrf()).param("from", "today"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void todayShowsTheNextLesson() throws Exception {
        // Linux, networking and Git is started through credit, but it waits for Module 0.
        mvc.perform(get("/"))
                .andExpect(content().string(Matchers.containsString("0. Interview core")))
                .andExpect(content().string(Matchers.containsString("Analyzing algorithms and Big-O")));

        mvc.perform(post("/courses/dsa/lessons/1/toggle").with(csrf()));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("0. Interview core")))
                .andExpect(content().string(Matchers.containsString("Arrays and array-backed lists")));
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
                .andExpect(content().string(Matchers.containsString("Interview day: talking through a problem")));
        mvc.perform(get("/courses/sql"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("1. Linux, networking and Git")));
    }
}
