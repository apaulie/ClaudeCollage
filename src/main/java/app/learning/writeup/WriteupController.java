package app.learning.writeup;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import app.learning.AppProperties;
import app.learning.web.NotFound;

/**
 * Write-ups for finished projects: a README, a review and a portfolio blurb. Each page asks one
 * question per box and builds the finished text at the bottom.
 */
@Controller
public class WriteupController {

    private static final DateTimeFormatter SAVED_TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    private final WriteupService writeups;
    private final ZoneId zone;

    public WriteupController(WriteupService writeups, AppProperties props) {
        this.writeups = writeups;
        this.zone = props.timeZone();
    }

    @GetMapping("/writeups")
    String list(@RequestParam(required = false) String course, Model model) {
        model.addAttribute("writeups", writeups.all());
        model.addAttribute("selectedCourse", course);
        model.addAttribute("projectName", "");
        return "writeups/list";
    }

    @PostMapping("/writeups")
    String create(
            @RequestParam(defaultValue = "") String projectName,
            @RequestParam(required = false) String courseId,
            Model model) {
        if (projectName.isBlank()) {
            model.addAttribute("writeups", writeups.all());
            model.addAttribute("selectedCourse", courseId);
            model.addAttribute("projectName", projectName);
            model.addAttribute("nameError", "Give the project a name");
            return "writeups/list";
        }

        long id = writeups.create(projectName, courseId);
        return "redirect:/writeups/" + id;
    }

    @GetMapping("/writeups/{id}")
    String show(@PathVariable long id, Model model) {
        Writeup writeup = find(id);
        model.addAttribute("writeup", writeup);
        model.addAttribute("course", writeups.courseOf(writeup).orElse(null));
        model.addAttribute("progress", writeups.progress(id));
        return "writeups/show";
    }

    @PostMapping("/writeups/{id}/rename")
    String rename(
            @PathVariable long id, @RequestParam(defaultValue = "") String projectName, RedirectAttributes flash) {
        find(id);

        if (projectName.isBlank()) {
            flash.addFlashAttribute("message", "The name can't be empty, so I kept the old one.");
            return "redirect:/writeups/" + id;
        }

        writeups.rename(id, projectName);
        flash.addFlashAttribute("message", "Renamed.");
        return "redirect:/writeups/" + id;
    }

    @PostMapping("/writeups/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        boolean deleted = writeups.delete(id);
        if (!deleted) {
            throw NotFound.of("Write-up");
        }

        flash.addFlashAttribute("message", "Write-up deleted.");
        return "redirect:/writeups";
    }

    @GetMapping("/writeups/{id}/{kindSlug}")
    String form(@PathVariable long id, @PathVariable String kindSlug, Model model) {
        Writeup writeup = find(id);
        WriteupKind kind = kind(kindSlug);
        Answers answers = writeups.answers(id, kind);

        addFormPage(model, writeup, kind, answers);
        model.addAttribute("savedAt", "");
        return "writeups/form";
    }

    /**
     * Saves the answers. The page posts here with htmx a moment after each change and gets back
     * just the finished-text section; without JavaScript, the Save button posts the whole form.
     */
    @PostMapping("/writeups/{id}/{kindSlug}")
    String save(
            @PathVariable long id,
            @PathVariable String kindSlug,
            @RequestParam Map<String, String> postedFields,
            HttpServletRequest request,
            Model model,
            RedirectAttributes flash) {
        Writeup writeup = find(id);
        WriteupKind kind = kind(kindSlug);
        Answers answers = writeups.save(id, kind, postedFields);

        boolean isHtmx = request.getHeader("HX-Request") != null;
        if (!isHtmx) {
            flash.addFlashAttribute("message", "Saved.");
            return "redirect:/writeups/" + id + "/" + kind.slug() + "#assembled";
        }

        String savedAt = "Saved at " + LocalTime.now(zone).format(SAVED_TIME);
        model.addAttribute("assembled", writeups.assemble(writeup, kind, answers));
        model.addAttribute("kind", kind);
        model.addAttribute("savedAt", savedAt);
        return "writeups/form :: assembled";
    }

    private void addFormPage(Model model, Writeup writeup, WriteupKind kind, Answers answers) {
        WriteupForm form = writeups.form(kind);
        List<AssembledText> assembled = writeups.assemble(writeup, kind, answers);

        model.addAttribute("writeup", writeup);
        model.addAttribute("course", writeups.courseOf(writeup).orElse(null));
        model.addAttribute("kind", kind);
        model.addAttribute("form", form);
        model.addAttribute("answers", answers.asMap());
        model.addAttribute("assembled", assembled);
        model.addAttribute("kinds", WriteupKind.values());
    }

    private Writeup find(long id) {
        return writeups.find(id).orElseThrow(() -> NotFound.of("Write-up"));
    }

    private static WriteupKind kind(String slug) {
        return WriteupKind.fromSlug(slug).orElseThrow(() -> NotFound.of("Write-up form"));
    }
}
