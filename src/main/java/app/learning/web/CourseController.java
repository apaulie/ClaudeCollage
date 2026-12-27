package app.learning.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.practice.PracticeService;
import app.learning.progress.CourseProgress;
import app.learning.progress.ProgressService;
import app.learning.review.FlashcardRepository;

@Controller
public class CourseController {

    private final Curriculum curriculum;
    private final ProgressService progress;
    private final PracticeService practice;
    private final FlashcardRepository cards;

    public CourseController(
            Curriculum curriculum, ProgressService progress, PracticeService practice, FlashcardRepository cards) {
        this.curriculum = curriculum;
        this.progress = progress;
        this.practice = practice;
        this.cards = cards;
    }

    @GetMapping("/courses")
    String list() {
        return "redirect:/map";
    }

    @GetMapping("/courses/{id}")
    String course(@PathVariable String id, Model model) {
        Course course = find(id);
        model.addAttribute("course", course);
        model.addAttribute("p", progress.of(course));
        model.addAttribute("progressById", progress.byId());
        model.addAttribute("entries", practice.recent(course.id(), 5));
        model.addAttribute("minutes", practice.minutesForCourse(course.id()));
        model.addAttribute("cardCount", cards.countByCourse(course.id()));
        return "course";
    }

    /** htmx: flips a lesson and sends back the row plus an updated progress bar. */
    @PostMapping("/courses/{id}/lessons/{index}/toggle")
    String toggleLesson(
            @PathVariable String id,
            @PathVariable int index,
            @RequestHeader(value = "HX-Request", required = false) String htmxHeader,
            @RequestParam(required = false) String from,
            Model model) {
        Course course = find(id);
        if (!course.hasLesson(index)) {
            throw NotFound.of("Lesson");
        }

        CourseProgress updatedProgress = progress.toggleLesson(course, index);
        ToggledItem item = new ToggledItem("lesson", index);
        return respond(htmxHeader, from, course, updatedProgress, item, model);
    }

    @PostMapping("/courses/{id}/project/toggle")
    String toggleProject(
            @PathVariable String id,
            @RequestHeader(value = "HX-Request", required = false) String htmxHeader,
            @RequestParam(required = false) String from,
            Model model) {
        Course course = find(id);
        if (!course.hasProject()) {
            throw NotFound.of("Project");
        }

        CourseProgress updatedProgress = progress.toggleProject(course);
        ToggledItem item = new ToggledItem("project", 0);
        return respond(htmxHeader, from, course, updatedProgress, item, model);
    }

    /**
     * After a toggle: back to the Today page if it came from there, a full page reload for
     * a plain form post, or just the changed pieces for htmx. The HX-Request header is
     * missing (null) unless htmx sent the request.
     */
    private String respond(
            String htmxHeader,
            String from,
            Course course,
            CourseProgress updatedProgress,
            ToggledItem item,
            Model model) {
        if ("today".equals(from)) {
            return "redirect:/";
        }

        boolean sentByHtmx = htmxHeader != null;
        if (!sentByHtmx) {
            return "redirect:/courses/" + course.id();
        }

        model.addAttribute("course", course);
        model.addAttribute("p", updatedProgress);
        model.addAttribute("kind", item.kind());
        model.addAttribute("index", item.index());

        // Null for the project, which is not a lesson; the template only reads it for lessons.
        model.addAttribute("lesson", course.lesson(item.index()));

        return "fragments/course-toggle";
    }

    private Course find(String id) {
        return curriculum.course(id).orElseThrow(() -> NotFound.of("Course"));
    }

    /** Which item was toggled: a lesson with its index, or the project (index 0). */
    private record ToggledItem(String kind, int index) {}
}
