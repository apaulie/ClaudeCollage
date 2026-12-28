package app.learning.content;

/** One step of setting up a project folder: what to do, why, and the commands. */
public record ScaffoldStep(String title, String explain, String commands) {

    public boolean hasCommands() {
        return commands != null && !commands.isBlank();
    }
}
