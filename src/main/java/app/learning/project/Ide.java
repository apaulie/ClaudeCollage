package app.learning.project;

import java.util.Optional;

/** The editors the project page knows how to open a folder in. */
public enum Ide {
    VSCODE(
            "VS Code",
            "code .",
            "In VS Code, File > Open Folder also works. Trust the folder when it asks, then open a terminal with Ctrl+`."),
    INTELLIJ(
            "IntelliJ IDEA",
            "idea .",
            "In IntelliJ, File > Open and pick the folder. For a Maven project it finds pom.xml and loads it."
                    + " If the idea command isn't found, turn it on under Tools > Create Command-line Launcher."),
    NEOVIM(
            "Neovim",
            "nvim .",
            "Neovim opens the folder in its file explorer. Use a second terminal tab, or tmux, for commands."),
    ZED("Zed", "zed .", "In Zed, File > Open also works. The terminal panel opens with Ctrl+`."),
    OTHER("Another editor", "", "Open the folder with your editor's Open Folder command.");

    private final String label;
    private final String openCommand;
    private final String howToOpen;

    Ide(String label, String openCommand, String howToOpen) {
        this.label = label;
        this.openCommand = openCommand;
        this.howToOpen = howToOpen;
    }

    public String label() {
        return label;
    }

    /** What to type in the project folder to open it, or an empty string for {@link #OTHER}. */
    public String openCommand() {
        return openCommand;
    }

    public String howToOpen() {
        return howToOpen;
    }

    public boolean hasOpenCommand() {
        return !openCommand.isEmpty();
    }

    /** The IDE named by a stored or submitted value, if it is one we know. */
    public static Optional<Ide> fromName(String name) {
        for (Ide ide : values()) {
            if (ide.name().equalsIgnoreCase(name)) {
                return Optional.of(ide);
            }
        }

        return Optional.empty();
    }
}
