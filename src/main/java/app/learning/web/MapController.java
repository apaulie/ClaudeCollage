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
        Map<String, CourseProgress> progressById = progress.byId();
        List<Group> groups = new ArrayList<>();
        List<Node> nodes = new ArrayList<>();

        int column = 0;
        for (Stage stage : curriculum.stages()) {
            String groupId = "stage-" + stage.number();
            groups.add(new Group(groupId, stage.label()));

            List<Course> stageCourses = curriculum.coursesInStage(stage.number());
            addColumn(nodes, stageCourses, groupId, column, progressById);
            column++;
        }

        // Optional courses go in one extra column after the last stage.
        if (!curriculum.optionalCourses().isEmpty()) {
            groups.add(new Group("optional", "Optional"));
            addColumn(nodes, curriculum.optionalCourses(), "optional", column, progressById);
        }

        List<Edge> edges = new ArrayList<>();
        for (Course course : curriculum.courses()) {
            for (String prerequisiteId : course.prerequisites()) {
                String edgeId = prerequisiteId + "->" + course.id();
                edges.add(new Edge(edgeId, prerequisiteId, course.id()));
            }
        }

        return new MapData(groups, nodes, edges);
    }

    private static void addColumn(
            List<Node> nodes,
            List<Course> courses,
            String groupId,
            int column,
            Map<String, CourseProgress> progressById) {
        int columnX = column * COLUMN_WIDTH;

        for (int row = 0; row < courses.size(); row++) {
            Course course = courses.get(row);
            CourseProgress courseProgress = progressById.get(course.id());

            nodes.add(new Node(
                    course.id(),
                    course.label(),
                    groupId,
                    courseProgress.status().css(),
                    courseProgress.percent(),
                    course.optional(),
                    columnX,
                    row * ROW_HEIGHT,
                    "/courses/" + course.id()));
        }
    }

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
}
