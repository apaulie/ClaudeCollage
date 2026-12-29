package app.learning.project;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import app.learning.content.ContentFiles;
import app.learning.content.ContentLoader;
import app.learning.content.ProjectBrief;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.CurriculumLoader;

/** Builds a launcher script and runs it for real with bash, against a stand-in claude command. */
class LauncherScriptTest {

    private static final String PROJECT = """
            title: Data structures library
            summary: A Java library.
            language: Java
            scaffold: java
            folder: dsa-library
            milestones: [{title: Set up the Maven project}]
            """;

    private static final String SCAFFOLD = """
            title: Java library
            tree: "{{folder}}/"
            folders: ["src/main/java/{{packagePath}}", "src/test/java/{{packagePath}}"]
            steps: [{title: Make it, explain: Why, commands: "mkdir -p ~/projects/{{folder}}"}]
            """;

    @TempDir
    Path home;

    private final Curriculum curriculum = loadRealCurriculum();
    private final Course course = curriculum.course("dsa").orElseThrow();
    private final ProjectBrief project = loadProject();

    @Test
    void theScriptSetsUpTheFolderAndStartsClaudeCode() throws Exception {
        String script = scriptFor(Ide.NEOVIM);

        RunResult run = runScript(script);

        assertThat(run.exitCode()).as(run.output()).isZero();
        Path projectFolder = home.resolve("projects/dsa-library");
        assertThat(projectFolder.resolve("src/main/java/io/github/apaulie/dsalibrary"))
                .isDirectory();
        assertThat(projectFolder.resolve("src/test/java/io/github/apaulie/dsalibrary"))
                .isDirectory();
        assertThat(Files.readString(projectFolder.resolve(".claude/guide.md")))
                .contains("Data structures library")
                .contains("running in Claude Code")
                .doesNotContain("Start over");
        assertThat(Files.readString(projectFolder.resolve("CLAUDE.md"))).contains("@.claude/guide.md");
        assertThat(Files.readString(projectFolder.resolve(".claude/guide.md"))).contains("never write code");

        String settings = Files.readString(projectFolder.resolve(".claude/settings.json"));
        assertThat(settings)
                .contains("\"deny\": [\"Edit\", \"Write\", \"NotebookEdit\"]")
                .contains("\"disableBypassPermissionsMode\": \"disable\"")
                .contains("\"outputStyle\": \"Project tutor\"")
                .contains("no-code-shell.sh")
                .contains("no-code-reply.sh")
                .contains("\"matcher\": \"mcp__.*\"");
        assertThat(projectFolder.resolve(".claude/hooks/no-code-shell.sh")).isExecutable();
        assertThat(projectFolder.resolve(".claude/hooks/no-code-reply.sh")).isExecutable();
        assertThat(Files.readString(projectFolder.resolve(".claude/output-styles/project-tutor.md")))
                .contains("name: Project tutor");
        assertThat(run.output()).contains("No-code guard on").contains("trust this folder");
        assertThat(Files.readString(home.resolve("claude-args.txt"))).contains(LauncherScript.OPENING_PROMPT);
    }

    @Test
    void theSettingsAreValidJson() throws Exception {
        JsonNode settings = JsonMapper.builder().build().readTree(LauncherScript.settingsJson());

        assertThat(settings.at("/permissions/deny").size()).isEqualTo(3);
        assertThat(settings.at("/hooks/PreToolUse/0/hooks/0/command").asString())
                .isEqualTo("\"$CLAUDE_PROJECT_DIR\"/.claude/hooks/no-code-shell.sh");
        assertThat(settings.at("/hooks/Stop/0/hooks/0/command").asString()).endsWith("no-code-reply.sh");
    }

    @Test
    void runningAgainKeepsTheOwnersFilesAndRefreshesTheGuard() throws Exception {
        String script = scriptFor(Ide.NEOVIM);
        Path projectFolder = home.resolve("projects/dsa-library");
        Files.createDirectories(projectFolder.resolve(".claude"));
        Files.writeString(projectFolder.resolve("CLAUDE.md"), "# My notes\n");

        runScript(script);
        Files.writeString(projectFolder.resolve(".claude/hooks/no-code-shell.sh"), "edited\n");
        RunResult secondRun = runScript(script);

        assertThat(secondRun.exitCode()).as(secondRun.output()).isZero();
        String claudeMd = Files.readString(projectFolder.resolve("CLAUDE.md"));
        assertThat(claudeMd).startsWith("# My notes");
        assertThat(claudeMd.split("@\\.claude/guide\\.md", -1)).hasSize(2);
        assertThat(Files.readString(projectFolder.resolve(".claude/hooks/no-code-shell.sh")))
                .contains("No-code guard from ClaudeCollage");
        assertThat(secondRun.output()).contains("No-code guard on");
    }

    @Test
    void aSettingsFileTheOwnerWroteIsKeptWithAWarning() throws Exception {
        Path projectFolder = home.resolve("projects/dsa-library");
        Files.createDirectories(projectFolder.resolve(".claude"));
        Files.writeString(projectFolder.resolve(".claude/settings.json"), "{\"mine\": true}\n");

        RunResult run = runScript(scriptFor(Ide.NEOVIM));

        assertThat(run.exitCode()).as(run.output()).isZero();
        assertThat(Files.readString(projectFolder.resolve(".claude/settings.json")))
                .contains("mine");
        assertThat(run.output()).contains("the no-code guard is NOT on");
    }

    @Test
    void withoutClaudeCodeItSaysHowToGetIt() throws Exception {
        RunResult run = runScript(scriptFor(Ide.NEOVIM), false);

        assertThat(run.exitCode()).isEqualTo(1);
        assertThat(run.output()).contains("isn't installed");
        assertThat(home.resolve("projects")).doesNotExist();
    }

    @Test
    void graphicalIdesOpenInTheBackground() {
        assertThat(scriptFor(Ide.VSCODE)).contains("nohup code . > /dev/null 2>&1 &");
        assertThat(scriptFor(Ide.INTELLIJ)).contains("nohup idea . > /dev/null 2>&1 &");
        assertThat(scriptFor(Ide.NEOVIM)).doesNotContain("nohup");
    }

    private String scriptFor(Ide ide) {
        String guide = GuidePrompt.build(course, "Stage 1: Foundations", project, ide, GuideSurface.CLAUDE_CODE);
        return LauncherScript.build(project, ide, guide);
    }

    private RunResult runScript(String script) throws IOException, InterruptedException {
        return runScript(script, true);
    }

    /** Runs the script with HOME set to a temp folder and, if asked, a fake claude on the PATH. */
    private RunResult runScript(String script, boolean withClaude) throws IOException, InterruptedException {
        Path scriptFile = home.resolve("launcher.sh");
        Files.writeString(scriptFile, script);

        Path binFolder = home.resolve("bin");
        Files.createDirectories(binFolder);
        Path fakeClaude = binFolder.resolve("claude");
        Files.deleteIfExists(fakeClaude);
        if (withClaude) {
            Files.writeString(fakeClaude, "#!/bin/sh\nprintf '%s\\n' \"$@\" > \"$HOME/claude-args.txt\"\n");
            Files.setPosixFilePermissions(fakeClaude, PosixFilePermissions.fromString("rwxr-xr-x"));
        }

        ProcessBuilder bash = new ProcessBuilder("bash", scriptFile.toString()).redirectErrorStream(true);
        Map<String, String> environment = bash.environment();
        environment.put("HOME", home.toString());
        environment.put("PATH", binFolder + ":/usr/bin:/bin");

        Process process = bash.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        return new RunResult(exitCode, output);
    }

    private ProjectBrief loadProject() {
        Map<String, String> files = Map.of("content/dsa/project.yaml", PROJECT, "scaffolds/java.yaml", SCAFFOLD);
        ContentFiles inMemory = new ContentFiles() {

            @Override
            public List<String> list() {
                return files.keySet().stream().sorted().toList();
            }

            @Override
            public Optional<String> read(String path) {
                return Optional.ofNullable(files.get(path));
            }
        };

        return new ContentLoader(curriculum).load(inMemory).project("dsa").orElseThrow();
    }

    private static Curriculum loadRealCurriculum() {
        InputStream yaml = LauncherScriptTest.class.getResourceAsStream("/curriculum/curriculum.yaml");
        return new CurriculumLoader().load(yaml, "curriculum.yaml");
    }

    private record RunResult(int exitCode, String output) {}
}
