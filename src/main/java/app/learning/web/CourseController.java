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
            @RequestHeader(value = "HX-Request", required = false) String htmx,
            @RequestParam(required = false) String from,
            Model model) {
        Course course = find(id);
        if (course.lesson(index) == null) {
            throw NotFound.of("Lesson");
        }
        CourseProgress p = progress.toggleLesson(course, index);
        return respond(htmx, from, course, p, model, "lesson", index);
    }

    @PostMapping("/courses/{id}/project/toggle")
    String toggleProject(
            @PathVariable String id,
            @RequestHeader(value = "HX-Request", required = false) String htmx,
            @RequestParam(required = false) String from,
            Model model) {
        Course course = find(id);
        if (!course.hasProject()) {
            throw NotFound.of("Project");
        }
        CourseProgress p = progress.toggleProject(course);
        return respond(htmx, from, course, p, model, "project", 0);
    }

    private String respond(
            String htmx, String from, Course course, CourseProgress p, Model model, String kind, int index) {
        if ("today".equals(from)) {
            return "redirect:/";
        }
        if (htmx == null) {
            return "redirect:/courses/" + course.id();
        }
        model.addAttribute("course", course);
        model.addAttribute("p", p);
        model.addAttribute("kind", kind);
        model.addAttribute("index", index);
        model.addAttribute("lesson", course.lesson(index));
        return "fragments/course-toggle";
    }

    private Course find(String id) {
        return curriculum.course(id).orElseThrow(() -> NotFound.of("Course"));
    }
}
