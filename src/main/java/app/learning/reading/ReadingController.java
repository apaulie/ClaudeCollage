package app.learning.reading;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import app.learning.content.ContentLibrary;
import app.learning.content.LessonContent;
import app.learning.content.QuizQuestion;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.Lesson;
import app.learning.progress.ProgressService;
import app.learning.support.MarkdownRenderer;
import app.learning.web.NotFound;

/** The reading for one lesson, its sources and its quiz. */
@Controller
public class ReadingController {

    /** Form fields for answers are named "q-" plus the question id. */
    private static final String ANSWER_FIELD_PREFIX = "q-";

    private final Curriculum curriculum;
    private final ContentLibrary library;
    private final QuizService quizzes;
    private final ProgressService progress;
    private final MarkdownRenderer markdown;

    public ReadingController(
            Curriculum curriculum,
            ContentLibrary library,
            QuizService quizzes,
            ProgressService progress,
            MarkdownRenderer markdown) {
        this.curriculum = curriculum;
        this.library = library;
        this.quizzes = quizzes;
        this.progress = progress;
        this.markdown = markdown;
    }

    @GetMapping("/courses/{id}/lessons/{index}")
    String lesson(@PathVariable String id, @PathVariable int index, Model model) {
        Course course = findCourse(id);
        Lesson lesson = findLesson(course, index);
        addLessonPage(course, lesson, model);
        return "lesson";
    }

    /** Grades the quiz. htmx gets the results panel; a plain form post gets the whole page. */
    @PostMapping("/courses/{id}/lessons/{index}/quiz")
    String submitQuiz(
            @PathVariable String id,
            @PathVariable int index,
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(value = "HX-Request", required = false) String htmxHeader,
            Model model) {
        Course course = findCourse(id);
        Lesson lesson = findLesson(course, index);
        LessonContent content = library.lesson(course.id(), index).orElseThrow(() -> NotFound.of("Quiz"));

        Map<String, List<String>> answersByQuestionId = answersFrom(form);
        QuizResult result = quizzes.grade(course, content, answersByQuestionId);

        model.addAttribute("result", result);
        model.addAttribute("questionViews", questionViews(content));

        boolean sentByHtmx = htmxHeader != null;
        if (sentByHtmx) {
            model.addAttribute("course", course);
            model.addAttribute("lesson", lesson);
            model.addAttribute("content", content);
            model.addAttribute("lessonDone", progress.of(course).isLessonDone(index));
            return "fragments/quiz-result";
        }

        addLessonPage(course, lesson, model);
        return "lesson";
    }

    private void addLessonPage(Course course, Lesson lesson, Model model) {
        int index = lesson.index();
        model.addAttribute("course", course);
        model.addAttribute("lesson", lesson);
        model.addAttribute("lessonDone", progress.of(course).isLessonDone(index));
        // Null at the first and last lesson; the template then leaves that link out.
        model.addAttribute("previousLesson", course.lesson(index - 1));
        model.addAttribute("nextLesson", course.lesson(index + 1));

        // A lesson with no reading written yet adds nothing more; the page then shows the course materials.
        library.lesson(course.id(), index).ifPresent(content -> {
            model.addAttribute("content", content);
            model.addAttribute("readingHtml", markdown.render(content.markdown()));
            model.addAttribute("questionViews", questionViews(content));
            quizzes.bestAttempt(course.id(), index).ifPresent(best -> model.addAttribute("bestAttempt", best));
        });
    }

    private List<QuestionView> questionViews(LessonContent content) {
        List<QuestionView> views = new ArrayList<>();

        for (QuizQuestion question : content.quiz().questions()) {
            List<String> choicesHtml =
                    question.choices().stream().map(markdown::renderInline).toList();
            QuestionView view = new QuestionView(
                    question, markdown.render(question.prompt()), choicesHtml, markdown.render(question.explain()));
            views.add(view);
        }

        return views;
    }

    /** Picks the answer fields ("q-...") out of the form, keyed by question id. */
    private static Map<String, List<String>> answersFrom(MultiValueMap<String, String> form) {
        Map<String, List<String>> answersByQuestionId = new HashMap<>();

        for (Map.Entry<String, List<String>> field : form.entrySet()) {
            String fieldName = field.getKey();
            if (fieldName.startsWith(ANSWER_FIELD_PREFIX)) {
                String questionId = fieldName.substring(ANSWER_FIELD_PREFIX.length());
                answersByQuestionId.put(questionId, field.getValue());
            }
        }

        return answersByQuestionId;
    }

    private Course findCourse(String id) {
        return curriculum.course(id).orElseThrow(() -> NotFound.of("Course"));
    }

    private static Lesson findLesson(Course course, int index) {
        if (!course.hasLesson(index)) {
            throw NotFound.of("Lesson");
        }

        return course.lesson(index);
    }
}
