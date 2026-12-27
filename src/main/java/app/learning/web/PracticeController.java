package app.learning.web;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import app.learning.practice.PracticeEntry;
import app.learning.practice.PracticeForm;
import app.learning.practice.PracticeService;
import app.learning.support.MarkdownRenderer;

/** The practice log: your written answers with the feedback on them. */
@Controller
public class PracticeController {

    private final PracticeService practice;
    private final MarkdownRenderer markdown;

    public PracticeController(PracticeService practice, MarkdownRenderer markdown) {
        this.practice = practice;
        this.markdown = markdown;
    }

    @GetMapping("/practice")
    String list(@RequestParam(required = false) String course, Model model) {
        // A missing or blank course means "every course" (null).
        String filter = course;
        if (course == null || course.isBlank()) {
            filter = null;
        }

        model.addAttribute("entries", practice.recent(filter, 200));
        model.addAttribute("filter", filter);
        return "practice/list";
    }

    @GetMapping("/practice/new")
    String newEntry(@RequestParam(required = false) String course, Model model) {
        PracticeForm form = new PracticeForm();
        form.setCourseId(course);
        form.setPracticedOn(practice.today());
        model.addAttribute("form", form);
        return "practice/form";
    }

    @PostMapping("/practice")
    String create(@Valid @ModelAttribute("form") PracticeForm form, BindingResult errors, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            return "practice/form";
        }
        long id = practice.create(form);
        flash.addFlashAttribute("message", "Saved to your practice log.");
        return "redirect:/practice/" + id;
    }

    @GetMapping("/practice/{id}")
    String show(@PathVariable long id, Model model) {
        PracticeEntry entry = find(id);
        model.addAttribute("entry", entry);
        model.addAttribute("answerHtml", markdown.render(entry.answerMd()));
        model.addAttribute("feedbackHtml", markdown.render(entry.feedbackMd()));
        return "practice/show";
    }

    @GetMapping("/practice/{id}/edit")
    String edit(@PathVariable long id, Model model) {
        PracticeEntry entry = find(id);
        model.addAttribute("entry", entry);
        model.addAttribute("form", PracticeForm.from(entry));
        return "practice/form";
    }

    @PostMapping("/practice/{id}")
    String update(
            @PathVariable long id,
            @Valid @ModelAttribute("form") PracticeForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {
        PracticeEntry entry = find(id);
        if (errors.hasErrors()) {
            model.addAttribute("entry", entry);
            return "practice/form";
        }
        practice.update(id, form);
        flash.addFlashAttribute("message", "Saved.");
        return "redirect:/practice/" + id;
    }

    @PostMapping("/practice/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        boolean deleted = practice.delete(id);
        if (!deleted) {
            throw NotFound.of("Practice entry");
        }
        flash.addFlashAttribute("message", "Entry deleted.");
        return "redirect:/practice";
    }

    /** htmx: live preview of Markdown and math while you type. */
    @PostMapping("/preview")
    String preview(
            @RequestParam(defaultValue = "text") String field, @RequestParam Map<String, String> params, Model model) {
        model.addAttribute("html", markdown.render(params.getOrDefault(field, "")));
        return "fragments/preview :: preview";
    }

    private PracticeEntry find(long id) {
        return practice.find(id).orElseThrow(() -> NotFound.of("Practice entry"));
    }
}
