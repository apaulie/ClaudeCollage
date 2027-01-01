package app.learning.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.CurriculumLoader;

class ContentLoaderTest {

    private static final String QUIZ_OF_FIVE = """
            summary: A test lesson.
            minutes: 30
            sources:
              - name: A book
            quiz:
              questions:
                - {id: one, kind: choice, prompt: P, choices: [a, b], answer: [0], explain: E}
                - {id: two, kind: multi, prompt: P, choices: [a, b, c], answer: [0, 2], explain: E}
                - {id: three, kind: short, prompt: P, accept: [ls -l], explain: E}
                - {id: four, kind: choice, prompt: P, choices: [a, b], answer: [1], explain: E}
                - {id: five, kind: choice, prompt: P, choices: [a, b], answer: [1], explain: E}
            """;

    private final Curriculum curriculum = loadRealCurriculum();
    private final ContentLoader loader = new ContentLoader(curriculum);

    @Test
    void theRealLessonsAndProjectsLoad() {
        ContentLibrary library = loader.load(new ClasspathContentFiles());

        assertThat(library.coursesWithReadings()).containsExactly("discrete-math", "dsa", "tools");
        assertThat(library.readingCount("tools")).isEqualTo(6);
        assertThat(library.readingCount("dsa")).isEqualTo(12);
        assertThat(library.lesson("tools", 1).orElseThrow().quiz().questions()).hasSizeBetween(5, 12);
        assertThat(library.project("dsa").orElseThrow().scaffold().tree())
                .contains("main/java/io/github/apaulie/interviewkit/")
                .doesNotContain("{{");

        // Every core module and the elective end in a weekend project with a brief.
        for (Course course : curriculum.coreCourses()) {
            assertThat(library.project(course.id())).as(course.id()).isPresent();
        }

        assertThat(library.project("dotnet")).isPresent();
    }

    @Test
    void aGoodLessonLoads() {
        Map<String, String> files = new TreeMap<>();
        files.put("content/tools/lesson-01.md", "## The shell\n\nText.");
        files.put("content/tools/lesson-01.yaml", QUIZ_OF_FIVE);

        LessonContent lesson = loader.load(inMemory(files)).lesson("tools", 1).orElseThrow();

        assertThat(lesson.quiz().questions())
                .extracting(QuizQuestion::id)
                .containsExactly("one", "two", "three", "four", "five");
        assertThat(lesson.quiz().rightAnswersToPass()).isEqualTo(4);
        assertThat(lesson.sources()).extracting(Source::name).containsExactly("A book");
    }

    @Test
    void listsEveryProblemAtOnce() {
        Map<String, String> files = new TreeMap<>();
        files.put("content/no-such-course/lesson-01.md", "text");
        files.put("content/tools/lesson-09.md", "text");
        files.put("content/tools/lesson-02.md", "text");
        files.put("content/tools/notes.txt", "text");
        files.put("content/tools/lesson-03.yaml", QUIZ_OF_FIVE);

        assertThatThrownBy(() -> loader.load(inMemory(files)))
                .isInstanceOf(ContentException.class)
                .satisfies(error -> assertThat(((ContentException) error).problems())
                        .anyMatch(problem -> problem.contains("no course 'no-such-course'"))
                        .anyMatch(problem -> problem.contains("has no lesson 9"))
                        .anyMatch(problem -> problem.contains("lesson-02.yaml: missing"))
                        .anyMatch(problem -> problem.contains("notes.txt"))
                        .anyMatch(problem -> problem.contains("lesson-03.md: missing")));
    }

    @Test
    void checksQuestionRules() {
        String badQuiz = """
                summary: S
                minutes: 10
                quiz:
                  questions:
                    - {id: one, kind: choice, prompt: P, choices: [a, b], answer: [0, 1], explain: E}
                    - {id: two, kind: multi, prompt: P, choices: [a], answer: [0], explain: E}
                    - {id: three, kind: short, prompt: P, explain: E}
                    - {id: three, kind: guess, prompt: P, explain: E}
                    - {id: Five, kind: choice, prompt: P, choices: [a, b], answer: [5], explain: E}
                """;
        Map<String, String> files =
                Map.of("content/tools/lesson-01.md", "text", "content/tools/lesson-01.yaml", badQuiz);

        assertThatThrownBy(() -> loader.load(inMemory(files)))
                .isInstanceOf(ContentException.class)
                .satisfies(error -> assertThat(((ContentException) error).problems())
                        .anyMatch(problem -> problem.contains("'one': a choice question needs exactly one answer"))
                        .anyMatch(problem -> problem.contains("'two': needs 2 to 6 choices"))
                        .anyMatch(problem -> problem.contains("'three': a short question needs at least one accept"))
                        .anyMatch(problem -> problem.contains("'three': the id is used twice"))
                        .anyMatch(problem -> problem.contains("kind must be choice, multi or short"))
                        .anyMatch(problem -> problem.contains("question id 'Five'")));
    }

    @Test
    void aProjectNeedsAKnownScaffold() {
        String project = """
                title: T
                summary: S
                language: Java
                scaffold: missing-one
                folder: my-project
                milestones: [{title: First}]
                """;
        Map<String, String> files = Map.of("content/dsa/project.yaml", project);

        assertThatThrownBy(() -> loader.load(inMemory(files)))
                .isInstanceOf(ContentException.class)
                .hasMessageContaining("no scaffold 'missing-one'");
    }

    @Test
    void scaffoldPlaceholdersAreFilledIn() {
        String project = """
                title: T
                summary: S
                language: Java
                scaffold: tiny
                folder: my-project
                milestones: [{title: First}]
                """;
        String scaffold = """
                title: Tiny
                tree: "{{folder}}/src/{{packagePath}}"
                steps:
                  - {title: Make it, explain: Why, commands: "mkdir -p ~/projects/{{folder}} # {{package}}"}
                """;
        Map<String, String> files = Map.of("content/dsa/project.yaml", project, "scaffolds/tiny.yaml", scaffold);

        ProjectBrief brief = loader.load(inMemory(files)).project("dsa").orElseThrow();

        assertThat(brief.scaffold().tree()).isEqualTo("my-project/src/io/github/apaulie/myproject");
        assertThat(brief.scaffold().steps().get(0).commands())
                .isEqualTo("mkdir -p ~/projects/my-project # io.github.apaulie.myproject");
        assertThat(brief.folderPath()).isEqualTo("~/projects/my-project");
    }

    private static ContentFiles inMemory(Map<String, String> files) {
        return new ContentFiles() {

            @Override
            public List<String> list() {
                return files.keySet().stream().sorted().toList();
            }

            @Override
            public Optional<String> read(String path) {
                return Optional.ofNullable(files.get(path));
            }
        };
    }

    private static Curriculum loadRealCurriculum() {
        InputStream yaml = ContentLoaderTest.class.getResourceAsStream("/curriculum/curriculum.yaml");
        return new CurriculumLoader().load(yaml, "curriculum.yaml");
    }
}
