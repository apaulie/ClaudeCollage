package app.learning.project;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.AppProperties;
import app.learning.content.ProjectBrief;
import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;
import app.learning.curriculum.Stage;

/**
 * The project space: which IDE you use, and the conversation with the project guide.
 * Each course project has its own conversation, so the guide stays on that project.
 */
@Service
public class ProjectService {

    /** Longest message you can send, so one paste can't run up a large bill. */
    public static final int MAX_MESSAGE_LENGTH = 6_000;

    /** How many earlier messages go to Claude with each new one. Older ones stay on the page. */
    static final int HISTORY_SENT = 40;

    /** How many messages the page shows. */
    static final int HISTORY_SHOWN = 200;

    private static final String IDE_SETTING = "ide";

    private final GuideMessageRepository messages;
    private final SettingRepository settings;
    private final GuideModel guideModel;
    private final Curriculum curriculum;
    private final Clock clock;
    private final ZoneId zone;
    private final int dailyMessageLimit;

    public ProjectService(
            GuideMessageRepository messages,
            SettingRepository settings,
            GuideModel guideModel,
            Curriculum curriculum,
            Clock clock,
            AppProperties props) {
        this.messages = messages;
        this.settings = settings;
        this.guideModel = guideModel;
        this.curriculum = curriculum;
        this.clock = clock;
        this.zone = props.timeZone();
        this.dailyMessageLimit = props.claudeDailyMessages();
    }

    public boolean guideIsConfigured() {
        return guideModel.isConfigured();
    }

    public int dailyMessageLimit() {
        return dailyMessageLimit;
    }

    /** The IDE you picked, or VS Code until you pick one. */
    @Transactional(readOnly = true)
    public Ide ide() {
        return settings.find(IDE_SETTING).flatMap(Ide::fromName).orElse(Ide.VSCODE);
    }

    @Transactional
    public void chooseIde(Ide ide) {
        settings.save(IDE_SETTING, ide.name());
    }

    @Transactional(readOnly = true)
    public List<GuideMessage> conversation(String courseId) {
        return messages.findLatest(courseId, HISTORY_SHOWN);
    }

    @Transactional(readOnly = true)
    public int messagesLeftToday() {
        int sentToday = messages.countUserMessagesSince(startOfToday());
        return Math.max(0, dailyMessageLimit - sentToday);
    }

    /**
     * Sends a message to the project guide and saves both it and the reply. Nothing is saved
     * if Claude can't be reached, so a failed message can simply be sent again.
     *
     * @throws GuideUnavailableException when the guide is off, today's limit is used up, or the API fails
     * @throws IllegalArgumentException  when the message is empty or too long
     */
    // Not one transaction: the call to Claude can take a minute, and a transaction would hold a
    // database connection the whole time. The two inserts after it are quick.
    public GuideReply ask(Course course, ProjectBrief project, String text) {
        String message = text.strip();
        if (message.isEmpty()) {
            throw new IllegalArgumentException("The message is empty.");
        }

        if (message.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    "That message is " + message.length() + " characters; the limit is " + MAX_MESSAGE_LENGTH + ".");
        }

        if (!guideModel.isConfigured()) {
            throw new GuideUnavailableException("The project guide is off: no API key is set.");
        }

        if (messagesLeftToday() == 0) {
            throw new GuideUnavailableException(
                    "You've used today's " + dailyMessageLimit + " guide messages. The count resets at midnight.");
        }

        Instant sentAt = clock.instant();
        List<GuideMessage> conversation = conversationToSend(course.id(), message, sentAt);
        String systemPrompt = GuidePrompt.build(course, stageLabel(course), project, ide(), GuideSurface.WEB_CHAT);

        GuideReply modelReply = guideModel.reply(systemPrompt, conversation);

        // The guide never writes code: any code block is taken out before it's shown or saved.
        String replyText = CodeBlockFilter.removeCodeBlocks(modelReply.text());
        GuideReply reply = new GuideReply(replyText, modelReply.declined());

        messages.insert(course.id(), GuideRole.USER, message, sentAt);
        messages.insert(course.id(), GuideRole.ASSISTANT, reply.text(), clock.instant());
        return reply;
    }

    /**
     * The launcher script for a project: run on your own computer, it sets up the folder for
     * Claude Code with the guide's instructions and starts it, on your Claude plan, no API key.
     */
    @Transactional(readOnly = true)
    public String launcherScript(Course course, ProjectBrief project) {
        Ide ide = ide();
        String guideInstructions =
                GuidePrompt.build(course, stageLabel(course), project, ide, GuideSurface.CLAUDE_CODE);
        return LauncherScript.build(project, ide, guideInstructions);
    }

    @Transactional
    public void startOver(String courseId) {
        messages.deleteConversation(courseId);
    }

    /**
     * The newest messages plus the new one. The API wants the first message to be the user's,
     * so a reply left at the front after trimming is dropped.
     */
    private List<GuideMessage> conversationToSend(String courseId, String newMessage, Instant sentAt) {
        List<GuideMessage> conversation = new ArrayList<>(messages.findLatest(courseId, HISTORY_SENT));

        while (!conversation.isEmpty() && !conversation.get(0).fromUser()) {
            conversation.remove(0);
        }

        // Not saved yet, so it has no id.
        GuideMessage newUserMessage = new GuideMessage(0, courseId, GuideRole.USER, newMessage, sentAt);
        conversation.add(newUserMessage);
        return conversation;
    }

    private String stageLabel(Course course) {
        if (course.stage() == null) {
            return "optional course";
        }

        return curriculum.stage(course.stage()).map(Stage::label).orElse("Stage " + course.stage());
    }

    private Instant startOfToday() {
        return LocalDate.now(clock.withZone(zone)).atStartOfDay(zone).toInstant();
    }
}
