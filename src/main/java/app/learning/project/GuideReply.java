package app.learning.project;

/**
 * What the guide model sent back. {@code declined} is true when Claude's safety checks
 * stopped the reply, in which case {@code text} is a short note saying so.
 */
public record GuideReply(String text, boolean declined) {}
