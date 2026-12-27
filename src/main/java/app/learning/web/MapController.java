package app.learning.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.Stage;
import app.learning.progress.CourseProgress;
import app.learning.progress.ProgressService;

/** The curriculum map: a graph of every course, colored by status, with prerequisite arrows. */
@Controller
public class MapController {

    static final int COLUMN_WIDTH = 270;
    static final int ROW_HEIGHT = 120;

    public record Group(String id, String label) {}

    public record Node(
            String id,
            String label,
            String parent,
            String status,
            int percent,
            boolean optional,
            int x,
            int y,
            String url) {}

    public record Edge(String id, String source, String target) {}

    public record MapData(List<Group> groups, List<Node> nodes, List<Edge> edges) {}

    private final Curriculum curriculum;
    private final ProgressService progress;

    public MapController(Curriculum curriculum, ProgressService progress) {
        this.curriculum = curriculum;
        this.progress = progress;
    }

    @GetMapping("/map")
    String map(Model model) {
        model.addAttribute("progress", progress.byId());
        return "map";
    }

    /** Graph data for Cytoscape. Stages are columns; each course sits in its stage's column. */
    @GetMapping("/map/data")
    @ResponseBody
    MapData data() {
        Map<String, CourseProgress> byId = progress.byId();
        List<Group> groups = new ArrayList<>();
        List<Node> nodes = new ArrayList<>();
        int column = 0;
        for (Stage stage : curriculum.stages()) {
            String group = "stage-" + stage.number();
            groups.add(new Group(group, stage.label()));
            addColumn(nodes, curriculum.coursesInStage(stage.number()), group, column++, byId);
        }
        if (!curriculum.optionalCourses().isEmpty()) {
            groups.add(new Group("optional", "Optional"));
            addColumn(nodes, curriculum.optionalCourses(), "optional", column, byId);
        }
        List<Edge> edges = new ArrayList<>();
        for (Course c : curriculum.courses()) {
            for (String pre : c.prerequisites()) {
                edges.add(new Edge(pre + "->" + c.id(), pre, c.id()));
            }
        }
        return new MapData(groups, nodes, edges);
    }

    private static void addColumn(
            List<Node> nodes, List<Course> courses, String group, int column, Map<String, CourseProgress> byId) {
        int row = 0;
        for (Course c : courses) {
            CourseProgress p = byId.get(c.id());
            nodes.add(new Node(
                    c.id(),
                    c.label(),
                    group,
                    p.status().css(),
                    p.percent(),
                    c.optional(),
                    column * COLUMN_WIDTH,
                    row++ * ROW_HEIGHT,
                    "/courses/" + c.id()));
        }
    }
}
