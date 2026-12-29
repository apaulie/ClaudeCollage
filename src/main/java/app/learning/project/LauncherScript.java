package app.learning.project;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import app.learning.content.ProjectBrief;

/**
 * Writes the launcher script for a project. Run on AP's own computer, it makes the project
 * folder and its empty folder layout, gives Claude Code the guide's instructions, turns on the
 * no-code guard, opens the IDE, and starts Claude Code.
 *
 * <p>The no-code guard has hard locks and a softer layer, and the script says which is which:
 * <ul>
 *   <li>Hard: Claude Code's file-editing tools are denied in the folder, a hook lets only
 *       read-only and test shell commands run, outside (MCP) tools are blocked, and the mode
 *       that skips permission checks is turned off.
 *   <li>Soft: the guide's instructions and a "Project tutor" output style say never to write
 *       code, and a hook logs any reply that has a code block in it to .claude/guide-slips.log.
 *       A reply can still slip; the log is the honest record of it.
 * </ul>
 *
 * <p>Claude Code signs in with AP's Claude plan, so this guide needs no API key.
 *
 * <p>Everything that comes from the project files goes into the script in a quoted heredoc
 * (no shell expansion) or is a checked folder name, so nothing in them can run as a command.
 */
final class LauncherScript {

    /** Ends the heredoc that holds the guide's instructions. */
    static final String GUIDE_END_MARKER = "CLAUDECOLLAGE_GUIDE_END";

    /** Ends the heredocs that hold the guard's files, which come from the app's own resources. */
    static final String GUARD_END_MARKER = "CLAUDECOLLAGE_GUARD_END";

    /** Tools Claude Code may not use in the project folder, so the guide can't write the project. */
    static final List<String> DENIED_TOOLS = List.of("Edit", "Write", "NotebookEdit");

    /** The output style's name, from the front matter of launcher/project-tutor.md. */
    static final String OUTPUT_STYLE = "Project tutor";

    /** Marks a .claude/settings.json that the launcher wrote, so a rerun may replace it. */
    static final String MANAGED_MARKER_FILE = ".claude/.claudecollage-guard";

    static final String OPENING_PROMPT =
            "Start the project guide. Look at this folder to see where I am, then help me with the next milestone.";

    private static final String SHELL_HOOK = readResource("launcher/no-code-shell.sh");

    private static final String REPLY_HOOK = readResource("launcher/no-code-reply.sh");

    private static final String TUTOR_STYLE = readResource("launcher/project-tutor.md");

    private LauncherScript() {}

    /** The script's file name, such as "dsa-library-guide.sh". */
    static String fileName(ProjectBrief project) {
        return project.folder() + "-guide.sh";
    }

    static String build(ProjectBrief project, Ide ide, String guideInstructions) {
        boolean instructionsCouldEndTheHeredoc = guideInstructions.lines().anyMatch(GUIDE_END_MARKER::equals);
        if (instructionsCouldEndTheHeredoc) {
            throw new IllegalArgumentException("The guide instructions contain the line " + GUIDE_END_MARKER);
        }

        StringBuilder script = new StringBuilder();
        appendHeader(script, project, ide);
        appendToolChecks(script);
        appendFolders(script, project);
        appendGuide(script, guideInstructions);
        appendGuard(script);
        appendOpenIde(script, ide);
        appendStartClaude(script);
        return script.toString();
    }

    private static void appendHeader(StringBuilder script, ProjectBrief project, Ide ide) {
        script.append("#!/usr/bin/env bash\n")
                .append("# Project guide launcher for \"")
                .append(oneLine(project.title()))
                .append("\", made by your learning app.\n")
                .append("#\n")
                .append("# What it does, on your own computer:\n")
                .append("#   1. Makes ")
                .append(project.folderPath())
                .append(" and its empty folder layout (directories only, no files).\n")
                .append("#   2. Writes the guide's instructions to .claude/guide.md and loads them from CLAUDE.md.\n")
                .append("#   3. Turns on the no-code guard in .claude/settings.json:\n")
                .append("#        hard locks: file editing is off, only read-only and test commands run,\n")
                .append("#        outside tools are off, and the skip-all-permissions mode is disabled;\n")
                .append("#        softer layer: a tutor output style says never to write code, and any reply\n")
                .append("#        with a code block is logged in .claude/guide-slips.log.\n")
                .append("#      A reply can still slip, so the log is the honest record. Your commits are the proof.\n")
                .append("#      Claude Code runs the hooks only once you trust the folder, so say yes when it asks.\n")
                .append("#   4. Opens the folder in ")
                .append(ide.label())
                .append(" and starts Claude Code there.\n")
                .append("#\n")
                .append(
                        "# Claude Code signs in with your Claude plan, so this uses your plan's usage, not an API key.\n")
                .append(
                        "# Run it again any time: it updates the guide's instructions and leaves your own files alone.\n")
                .append('\n')
                .append("set -euo pipefail\n")
                .append('\n')
                .append("project_folder=\"$HOME/projects/")
                .append(project.folder())
                .append("\"\n")
                .append('\n');
    }

    private static void appendToolChecks(StringBuilder script) {
        script.append("if ! command -v claude > /dev/null 2>&1; then\n")
                .append("    echo \"Claude Code (the claude command) isn't installed, or isn't on your PATH.\"\n")
                .append(
                        "    echo \"Install it (see claude.com/claude-code), run claude once to sign in, then run this again.\"\n")
                .append("    exit 1\n")
                .append("fi\n")
                .append('\n')
                .append("if ! command -v jq > /dev/null 2>&1; then\n")
                .append("    echo \"The no-code guard needs jq to read Claude Code's hook input.\"\n")
                .append(
                        "    echo \"Install it (sudo pacman -S jq on Omarchy, sudo apt install jq on Debian), then run this again.\"\n")
                .append("    exit 1\n")
                .append("fi\n")
                .append('\n');
    }

    private static void appendFolders(StringBuilder script, ProjectBrief project) {
        script.append("echo \"Setting up $project_folder\"\n").append("mkdir -p \"$project_folder/.claude\"\n");

        for (String folder : project.scaffold().folders()) {
            script.append("mkdir -p \"$project_folder/").append(folder).append("\"\n");
        }

        script.append("cd \"$project_folder\"\n").append('\n');
    }

    private static void appendGuide(StringBuilder script, String guideInstructions) {
        script.append("# The guide's instructions. Rewritten on every run, so edits here don't last.\n")
                .append("cat > .claude/guide.md << '")
                .append(GUIDE_END_MARKER)
                .append("'\n")
                .append(guideInstructions.strip())
                .append('\n')
                .append(GUIDE_END_MARKER)
                .append('\n')
                .append('\n')
                .append("# Load the guide from CLAUDE.md, keeping anything already in it.\n")
                .append("guide_import='@.claude/guide.md'\n")
                .append("if [ ! -f CLAUDE.md ]; then\n")
                .append("    printf '# Project guide from the learning app\\n%s\\n' \"$guide_import\" > CLAUDE.md\n")
                .append("elif ! grep -qxF \"$guide_import\" CLAUDE.md; then\n")
                .append(
                        "    printf '\\n# Project guide from the learning app\\n%s\\n' \"$guide_import\" >> CLAUDE.md\n")
                .append("fi\n")
                .append('\n');
    }

    private static void appendGuard(StringBuilder script) {
        script.append("# The no-code guard. Its files are rewritten on every run, so edits here don't last.\n")
                .append("mkdir -p .claude/hooks .claude/output-styles\n");

        appendGuardFile(script, ".claude/hooks/no-code-shell.sh", SHELL_HOOK);
        appendGuardFile(script, ".claude/hooks/no-code-reply.sh", REPLY_HOOK);
        script.append("chmod +x .claude/hooks/no-code-shell.sh .claude/hooks/no-code-reply.sh\n");
        appendGuardFile(script, ".claude/output-styles/project-tutor.md", TUTOR_STYLE);
        script.append('\n');

        script.append("# The guard's settings. A settings.json you wrote yourself is kept, with a warning.\n")
                .append("if [ -f .claude/settings.json ] && [ ! -f ")
                .append(MANAGED_MARKER_FILE)
                .append(" ]; then\n")
                .append(
                        "    echo \"Kept your own .claude/settings.json, so the no-code guard is NOT on in this folder.\"\n")
                .append("    echo \"Rename that file and run this again to turn the guard on.\"\n")
                .append("else\n")
                .append("    cat > .claude/settings.json << '")
                .append(GUARD_END_MARKER)
                .append("'\n")
                .append(settingsJson())
                .append(GUARD_END_MARKER)
                .append('\n')
                .append("    echo \"Written by the ClaudeCollage launcher; it may replace .claude/settings.json.\" > ")
                .append(MANAGED_MARKER_FILE)
                .append('\n')
                .append(
                        "    echo \"No-code guard on: file editing off, read-only and test commands only, slips logged.\"\n")
                .append("fi\n")
                .append('\n');
    }

    private static void appendGuardFile(StringBuilder script, String path, String contents) {
        script.append("cat > ")
                .append(path)
                .append(" << '")
                .append(GUARD_END_MARKER)
                .append("'\n")
                .append(contents.strip())
                .append('\n')
                .append(GUARD_END_MARKER)
                .append('\n');
    }

    /** Claude Code's settings for the folder: the denied tools, the hooks and the output style. */
    static String settingsJson() {
        String deniedTools = DENIED_TOOLS.stream()
                .map(tool -> "\"" + tool + "\"")
                .reduce((first, second) -> first + ", " + second)
                .orElse("");

        return """
                {
                  "permissions": {
                    "deny": [%s],
                    "disableBypassPermissionsMode": "disable"
                  },
                  "outputStyle": "%s",
                  "hooks": {
                    "PreToolUse": [
                      {
                        "matcher": "Bash",
                        "hooks": [{"type": "command", "command": "\\"$CLAUDE_PROJECT_DIR\\"/.claude/hooks/no-code-shell.sh"}]
                      },
                      {
                        "matcher": "mcp__.*",
                        "hooks": [{"type": "command", "command": "echo 'Blocked by the no-code guard: outside tools are off in this project folder.' >&2; exit 2"}]
                      }
                    ],
                    "Stop": [
                      {
                        "hooks": [{"type": "command", "command": "\\"$CLAUDE_PROJECT_DIR\\"/.claude/hooks/no-code-reply.sh"}]
                      }
                    ]
                  }
                }
                """.formatted(deniedTools, OUTPUT_STYLE);
    }

    /** Graphical IDEs open in the background; Neovim and "another editor" get a note instead. */
    private static void appendOpenIde(StringBuilder script, Ide ide) {
        boolean opensInItsOwnWindow = ide == Ide.VSCODE || ide == Ide.INTELLIJ || ide == Ide.ZED;
        if (!opensInItsOwnWindow) {
            script.append("echo \"Open this folder in your editor in another terminal: cd $project_folder\"\n")
                    .append('\n');
            return;
        }

        String command = ide.openCommand().split(" ")[0];
        script.append("if command -v ")
                .append(command)
                .append(" > /dev/null 2>&1; then\n")
                .append("    nohup ")
                .append(ide.openCommand())
                .append(" > /dev/null 2>&1 &\n")
                .append("else\n")
                .append("    echo \"Couldn't find the ")
                .append(command)
                .append(" command, so open this folder in ")
                .append(ide.label())
                .append(" yourself: $project_folder\"\n")
                .append("fi\n")
                .append('\n');
    }

    private static void appendStartClaude(StringBuilder script) {
        script.append("echo \"Starting Claude Code as your project guide. Type /exit to leave.\"\n")
                .append(
                        "echo \"If it asks whether you trust this folder, say yes: Claude Code only runs a folder's\"\n")
                .append("echo \"hooks after that, so the guard's command check and slip log stay off until you do.\"\n")
                .append("exec claude \"")
                .append(OPENING_PROMPT)
                .append("\"\n");
    }

    private static String readResource(String path) {
        try (InputStream in = LauncherScript.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + path);
            }

            String contents = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            boolean couldEndTheHeredoc = contents.lines().anyMatch(GUARD_END_MARKER::equals);
            if (couldEndTheHeredoc) {
                throw new IllegalStateException(path + " contains the line " + GUARD_END_MARKER);
            }

            return contents;
        } catch (IOException readError) {
            throw new UncheckedIOException(readError);
        }
    }

    /** Keeps a title on one comment line. */
    private static String oneLine(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }
}
