package app.learning.project;

/** Where the project guide runs, since what it can see and do differs. */
public enum GuideSurface {
    /** The chat on the project page, through the API. It sees only what AP pastes. */
    WEB_CHAT,

    /** Claude Code in the project folder on AP's computer, started by the launcher script. */
    CLAUDE_CODE
}
