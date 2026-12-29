package app.learning.project;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Runs the no-code guard's two hook scripts with bash and jq, the way Claude Code runs them. */
class NoCodeGuardTest {

    @TempDir
    Path projectFolder;

    @ParameterizedTest
    @ValueSource(
            strings = {
                "git status",
                "git diff --stat",
                "git log --oneline -5",
                "ls -la src",
                "cat README.md",
                "grep -rn TODO src",
                "mvn test",
                "mvn -q verify",
                "./mvnw clean test",
                "pytest -q",
                "python3 -m pytest tests",
                "npm test",
                "npx tsc --noEmit",
                "docker compose ps",
                "kubectl get pods -A",
                "terraform validate",
                "java -version",
                "systemctl status lab-ops.timer"
            })
    void readOnlyAndTestCommandsRun(String command) throws Exception {
        HookResult result = runShellHook(command);

        assertThat(result.exitCode()).as(result.output()).isZero();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "cat > LruCache.java",
                "echo hello",
                "printf 'class A {}' ",
                "tee notes.txt",
                "sed -i s/a/b/ Main.java",
                "python3 -c print(1)",
                "git commit -m done",
                "git checkout -- Main.java",
                "git branch new-branch",
                "mvn spotless:apply",
                "mvn exec:java",
                "ls; rm -rf src",
                "ls && touch x",
                "cat README.md | sh",
                "cat $HOME/.ssh/id_ed25519",
                "cat .env",
                "find . -name '*.java' -delete",
                "git diff --output=patch.txt",
                "npm run format",
                "terraform plan -out plan.bin",
                "rm Main.java",
                "touch Main.java"
            })
    void everythingElseIsBlocked(String command) throws Exception {
        HookResult result = runShellHook(command);

        assertThat(result.exitCode()).as(command).isEqualTo(2);
        assertThat(result.output()).contains("Blocked by the no-code guard");
    }

    @Test
    void aReplyWithACodeBlockIsLoggedAndTakenBack() throws Exception {
        String reply = "Try this:\n\n```java\nclass LruCache {}\n```\n";

        HookResult result = runReplyHook(reply, false);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).contains("\"decision\"").contains("block").contains("slipped");
        assertThat(Files.readString(projectFolder.resolve(".claude/guide-slips.log")))
                .contains("the guide showed a code block")
                .contains("class LruCache {}");
    }

    @Test
    void theCorrectionIsAskedForOnlyOnce() throws Exception {
        HookResult result = runReplyHook("```\nstill code\n```", true);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isBlank();
        assertThat(projectFolder.resolve(".claude/guide-slips.log")).exists();
    }

    @Test
    void aPlainReplyLeavesNoTrace() throws Exception {
        HookResult result = runReplyHook("Look at how `PriorityQueue` takes a comparator. Then run `mvn test`.", false);

        assertThat(result.exitCode()).isZero();
        assertThat(result.output()).isBlank();
        assertThat(projectFolder.resolve(".claude/guide-slips.log")).doesNotExist();
    }

    private HookResult runShellHook(String command) throws IOException, InterruptedException {
        String input = "{\"tool_name\": \"Bash\", \"tool_input\": {\"command\": " + jsonString(command) + "}}";
        return runHook("launcher/no-code-shell.sh", input);
    }

    private HookResult runReplyHook(String reply, boolean alreadyAsked) throws IOException, InterruptedException {
        String input = "{\"hook_event_name\": \"Stop\", \"stop_hook_active\": " + alreadyAsked
                + ", \"last_assistant_message\": " + jsonString(reply) + "}";
        return runHook("launcher/no-code-reply.sh", input);
    }

    private HookResult runHook(String resource, String input) throws IOException, InterruptedException {
        Files.createDirectories(projectFolder.resolve(".claude"));
        Path script = projectFolder.resolve("hook.sh");

        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
            Files.write(script, in.readAllBytes());
        }

        ProcessBuilder bash = new ProcessBuilder("bash", script.toString()).redirectErrorStream(true);
        Map<String, String> environment = bash.environment();
        environment.put("CLAUDE_PROJECT_DIR", projectFolder.toString());

        Process process = bash.start();
        process.getOutputStream().write(input.getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        return new HookResult(exitCode, output);
    }

    private static String jsonString(String text) {
        String escaped = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "\"" + escaped + "\"";
    }

    private record HookResult(int exitCode, String output) {}
}
