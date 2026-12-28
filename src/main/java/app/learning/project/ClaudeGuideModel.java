package app.learning.project;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaCacheControlEphemeral;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.BetaTextBlock;
import com.anthropic.models.beta.messages.MessageCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import app.learning.AppProperties;

/**
 * Talks to Claude through the Anthropic API.
 *
 * <p>Settings worth knowing:
 *
 * <ul>
 *   <li>Effort is {@code medium}: quick, considered replies for tutoring, not long research.
 *   <li>Server-side fallbacks are on: if Claude's safety checks decline a message, the API
 *       retries on another model instead of failing.
 *   <li>Prompt caching is on, so the long system prompt and earlier messages are billed at the
 *       cheaper cached rate on each new turn.
 *   <li>Only the text of earlier replies is sent back, never thinking blocks, so trimming old
 *       messages from the front of the conversation is safe.
 * </ul>
 */
@Component
public class ClaudeGuideModel implements GuideModel {

    private static final Logger LOG = LoggerFactory.getLogger(ClaudeGuideModel.class);
    private static final long MAX_REPLY_TOKENS = 16_000L;
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(3);

    private final String model;

    /** Empty when no API key is set: the guide is off and the page says how to turn it on. */
    private final Optional<AnthropicClient> client;

    public ClaudeGuideModel(AppProperties props) {
        this.model = props.claudeModel();
        this.client = buildClient(props);
    }

    @Override
    public boolean isConfigured() {
        return client.isPresent();
    }

    @Override
    public GuideReply reply(String systemPrompt, List<GuideMessage> conversation) {
        AnthropicClient anthropic =
                client.orElseThrow(() -> new GuideUnavailableException("The project guide has no API key set."));

        MessageCreateParams params = buildRequest(systemPrompt, conversation);

        BetaMessage response;
        try {
            response = anthropic.beta().messages().create(params);
        } catch (UnauthorizedException badKey) {
            throw new GuideUnavailableException("The API key was rejected. Check ANTHROPIC_API_KEY in .env.", badKey);
        } catch (RateLimitException tooMany) {
            throw new GuideUnavailableException(
                    "Claude is busy or the account hit its rate limit. Try again in a minute.", tooMany);
        } catch (AnthropicServiceException apiError) {
            LOG.warn("Claude API error {}: {}", apiError.statusCode(), apiError.getMessage());
            throw new GuideUnavailableException(
                    "Claude couldn't answer just now (error " + apiError.statusCode() + ").", apiError);
        } catch (AnthropicException connectionError) {
            LOG.warn("Could not reach the Claude API: {}", connectionError.getMessage());
            throw new GuideUnavailableException(
                    "The server couldn't reach Claude. Check its internet connection.", connectionError);
        }

        return toReply(response);
    }

    private MessageCreateParams buildRequest(String systemPrompt, List<GuideMessage> conversation) {
        MessageCreateParams.Builder request = MessageCreateParams.builder()
                .model(model)
                .maxTokens(MAX_REPLY_TOKENS)
                .system(systemPrompt)
                .outputConfig(BetaOutputConfig.builder()
                        .effort(BetaOutputConfig.Effort.MEDIUM)
                        .build())
                .cacheControl(BetaCacheControlEphemeral.builder().build())
                .fallbacksDefault()
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01);

        for (GuideMessage message : conversation) {
            if (message.fromUser()) {
                request.addUserMessage(message.body());
            } else {
                request.addAssistantMessage(message.body());
            }
        }

        return request.build();
    }

    private static GuideReply toReply(BetaMessage response) {
        boolean declined =
                response.stopReason().map(BetaStopReason.REFUSAL::equals).orElse(false);
        if (declined) {
            return new GuideReply(
                    "I can't help with that one. Let's get back to the project: what are you working on right now?",
                    true);
        }

        String text = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(BetaTextBlock::text)
                .collect(Collectors.joining("\n\n"))
                .strip();

        boolean cutOff =
                response.stopReason().map(BetaStopReason.MAX_TOKENS::equals).orElse(false);
        if (cutOff) {
            text = text + "\n\n*(This reply hit its length limit and was cut short. Ask me to continue.)*";
        }

        if (text.isEmpty()) {
            text = "I didn't get a reply that time. Could you send that again?";
        }

        return new GuideReply(text, false);
    }

    private static Optional<AnthropicClient> buildClient(AppProperties props) {
        if (!props.hasClaudeApiKey()) {
            return Optional.empty();
        }

        AnthropicClient anthropic = AnthropicOkHttpClient.builder()
                .apiKey(props.claudeApiKey().strip())
                .timeout(REQUEST_TIMEOUT)
                .build();
        return Optional.of(anthropic);
    }
}
