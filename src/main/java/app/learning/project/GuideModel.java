package app.learning.project;

import java.util.List;

/**
 * The language model behind the project guide. The app uses {@link ClaudeGuideModel};
 * tests swap in a fake so they never call the API.
 */
public interface GuideModel {

    /** False when no API key is set, so the page can explain how to turn the guide on. */
    boolean isConfigured();

    /**
     * Sends the conversation and returns the guide's next message.
     *
     * @param systemPrompt the project's instructions and guardrails
     * @param conversation the messages so far, oldest first; the last one is from the user
     * @throws GuideUnavailableException when the API can't be reached or refuses the request
     */
    GuideReply reply(String systemPrompt, List<GuideMessage> conversation);
}
