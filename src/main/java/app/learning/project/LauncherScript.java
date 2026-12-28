package app.learning.project;

import java.util.List;

import app.learning.content.ProjectBrief;

/**
 * Writes the launcher script for a project. Run on AP's own computer, it makes the project
 * folder and its empty folder layout, gives Claude Code the guide's instructions, turns off
 * file editing for Claude Code in that folder, opens the IDE, and starts Claude Code.
 *
 * <p>Claude Code signs in with AP's Claude plan, so this guide needs no API key.
 *
 * <p>Everything that comes from the project files goes into the script in a quoted heredoc
 * (no shell expansion) or is a checked folder name, so nothing in them can run as a command.
 */
final class LauncherScript {

    /** Ends the heredoc that holds the guide's instructions. */
    static final String GUIDE_END_MARKER = "CLAUDECOLLAGE_GUIDE_END";

    /** Tools Claude Code may not use in the project folder, so the guide can't write the project. */
    static final List<String> DENIED_TOOLS = List.of("Edit", "Write", "NotebookEdit");

    static final String OPENING_PROMPT =
            "Start the project guide. Look at this folder to see where I am, then help me with the next milestone.";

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
        appendClaudeCheck(script);
        appendFolders(script, project);
        appendGuide(script, guideInstructions);
        appendSettings(script);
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
                .append("#   3. Turns off file editing for Claude Code in this folder (.claude/settings.local.json),\n")
                .append("#      so the guide shows you what to write instead of writing it for you.\n")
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

    private static void appendClaudeCheck(StringBuilder script) {
        script.append("if ! command -v claude > /dev/null 2>&1; then\n")
                .append("    echo \"Claude Code (the claude command) isn't installed, or isn't on your PATH.\"\n")
                .append(
                        "    echo \"Install it (see claude.com/claude-code), run claude once to sign in, then run this again.\"\n")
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

    private static void appendSettings(StringBuilder script) {
        String deniedTools = DENIED_TOOLS.stream()
                .map(tool -> "\"" + tool + "\"")
                .reduce((first, second) -> first + ", " + second)
                .orElse("");

        script.append("# No file editing for Claude Code here: you write the code, the guide helps.\n")
                .append("if [ -f .claude/settings.local.json ]; then\n")
                .append(
                        "    echo \"Kept your own .claude/settings.local.json. For the guide to stay hands-off, its\"\n")
                .append("    echo \"permissions.deny list should include ")
                .append(String.join(", ", DENIED_TOOLS))
                .append(".\"\n")
                .append("else\n")
                .append("    cat > .claude/settings.local.json << 'CLAUDECOLLAGE_SETTINGS_END'\n")
                .append("{\n")
                .append("  \"permissions\": {\n")
                .append("    \"deny\": [")
                .append(deniedTools)
                .append("]\n")
                .append("  }\n")
                .append("}\n")
                .append("CLAUDECOLLAGE_SETTINGS_END\n")
                .append("fi\n")
                .append('\n');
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
                .append("exec claude \"")
                .append(OPENING_PROMPT)
                .append("\"\n");
    }

    /** Keeps a title on one comment line. */
    private static String oneLine(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }
}
