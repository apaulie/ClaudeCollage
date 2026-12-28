package app.learning.project;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import app.learning.content.ContentLibrary;
import app.learning.content.ProjectBrief;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.support.MarkdownRenderer;
import app.learning.web.NotFound;

/** A course project's own space: the brief, folder setup for your IDE, and the guide. */
@Controller
public class ProjectController {

    private final Curriculum curriculum;
    private final ContentLibrary library;
    private final ProjectService projects;
    private final MarkdownRenderer markdown;

    public ProjectController(
            Curriculum curriculum, ContentLibrary library, ProjectService projects, MarkdownRenderer markdown) {
        this.curriculum = curriculum;
        this.library = library;
        this.projects = projects;
        this.markdown = markdown;
    }

    @GetMapping("/courses/{id}/project")
    String project(@PathVariable String id, Model model) {
        Course course = findCourseWithProject(id);

        boolean briefWritten = library.project(course.id()).isPresent();
        if (!briefWritten) {
            model.addAttribute("course", course);
            return "project-pending";
        }

        addPage(course, model);
        return "project";
    }

    /** The Claude Code launcher script, as a download. It runs on your computer, not the server. */
    @GetMapping("/courses/{id}/project/launcher.sh")
    ResponseEntity<String> launcher(@PathVariable String id) {
        Course course = findCourseWithProject(id);
        ProjectBrief project = findBrief(course);

        String script = projects.launcherScript(course, project);
        ContentDisposition download = ContentDisposition.attachment()
                .filename(LauncherScript.fileName(project))
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/x-shellscript;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, download.toString())
                .body(script);
    }

    @PostMapping("/courses/{id}/project/ide")
    String chooseIde(@PathVariable String id, @RequestParam String ide, RedirectAttributes redirect) {
        Course course = findCourseWithProject(id);
        Ide chosen = Ide.fromName(ide).orElseThrow(() -> new IllegalArgumentException("Unknown IDE " + ide));

        projects.chooseIde(chosen);
        redirect.addFlashAttribute("message", "Set to " + chosen.label() + ". The steps below use it now.");
        return "redirect:/courses/" + course.id() + "/project#open-folder";
    }

    /** Sends a message to the guide. htmx gets the updated conversation; a plain post reloads the page. */
    @PostMapping("/courses/{id}/project/messages")
    String sendMessage(
            @PathVariable String id,
            @RequestParam String text,
            @RequestHeader(value = "HX-Request", required = false) String htmxHeader,
            RedirectAttributes redirect,
            Model model) {
        Course course = findCourseWithProject(id);
        ProjectBrief project = findBrief(course);

        String problem = "";
        try {
            projects.ask(course, project, text);
        } catch (GuideUnavailableException | IllegalArgumentException cannotSend) {
            problem = cannotSend.getMessage();
        }

        boolean sentByHtmx = htmxHeader != null;
        if (!sentByHtmx) {
            if (!problem.isEmpty()) {
                redirect.addFlashAttribute("message", problem);
            }

            return "redirect:/courses/" + course.id() + "/project#guide";
        }

        addConversation(course, model);
        model.addAttribute("problem", problem);
        model.addAttribute("unsentText", unsentTextAfter(problem, text));
        return "fragments/guide :: conversation";
    }

    @PostMapping("/courses/{id}/project/messages/clear")
    String startOver(@PathVariable String id, RedirectAttributes redirect) {
        Course course = findCourseWithProject(id);
        projects.startOver(course.id());
        redirect.addFlashAttribute("message", "Started a new conversation with the guide.");
        return "redirect:/courses/" + course.id() + "/project#guide";
    }

    private void addPage(Course course, Model model) {
        ProjectBrief project = findBrief(course);

        model.addAttribute("course", course);
        model.addAttribute("project", project);
        model.addAttribute("summaryHtml", markdown.render(project.summary()));
        Ide ide = projects.ide();
        model.addAttribute("ide", ide);
        model.addAttribute("openCommands", openCommands(project, ide));
        model.addAttribute("launcherFileName", LauncherScript.fileName(project));
        model.addAttribute("ides", Ide.values());
        model.addAttribute(
                "stepExplanations",
                project.scaffold().steps().stream()
                        .map(step -> markdown.render(step.explain()))
                        .toList());
        model.addAttribute("problem", "");
        model.addAttribute("unsentText", "");
        addConversation(course, model);
    }

    private void addConversation(Course course, Model model) {
        model.addAttribute("course", course);
        model.addAttribute("guideOn", projects.guideIsConfigured());
        model.addAttribute("messagesLeft", projects.messagesLeftToday());
        model.addAttribute("dailyLimit", projects.dailyMessageLimit());
        model.addAttribute("maxLength", ProjectService.MAX_MESSAGE_LENGTH);
        model.addAttribute(
                "messages",
                projects.conversation(course.id()).stream()
                        .map(message -> new MessageView(message, markdown.render(message.body())))
                        .toList());
    }

    /** What to type on your own computer to open the project folder in your IDE. */
    private static String openCommands(ProjectBrief project, Ide ide) {
        String changeFolder = "cd " + project.folderPath();
        if (!ide.hasOpenCommand()) {
            return changeFolder;
        }

        return changeFolder + "\n" + ide.openCommand();
    }

    /** When sending failed, the text goes back into the box so nothing typed is lost. */
    private static String unsentTextAfter(String problem, String text) {
        if (problem.isEmpty()) {
            return "";
        }

        return text;
    }

    private Course findCourseWithProject(String id) {
        Course course = curriculum.course(id).orElseThrow(() -> NotFound.of("Course"));
        if (!course.hasProject()) {
            throw NotFound.of("Project");
        }

        return course;
    }

    /** A course with a project in the curriculum but no project.yaml yet gets a page that says so. */
    private ProjectBrief findBrief(Course course) {
        return library.project(course.id()).orElseThrow(() -> NotFound.of("Project brief"));
    }

    /** A guide message with its Markdown turned into HTML. */
    public record MessageView(GuideMessage message, String html) {}
}
