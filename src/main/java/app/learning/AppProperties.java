package app.learning;

import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings read from {@code application.yml} and environment variables
 * ({@code APP_USERNAME}, {@code APP_PASSWORD_HASH}, ...).
 *
 * @param username         the one account that can sign in
 * @param password         a plain password, hashed at startup (handy for local runs)
 * @param passwordHash     a bcrypt hash, preferred on the server
 * @param timeZone         used for "today", "this week" and the review calendar
 * @param weeklyHoursGoal  study hours planned per week, shown on the Today view
 * @param curriculum       where to load the curriculum YAML from
 * @param claudeApiKey     an Anthropic API key for the project guide; blank turns the guide off
 * @param claudeModel      the Claude model the project guide uses
 * @param claudeDailyMessages how many messages you can send the project guide per day, to cap spending
 */
@ConfigurationProperties("app")
public record AppProperties(
        @DefaultValue("ap") String username,
        String password,
        String passwordHash,
        @DefaultValue("America/Chicago") ZoneId timeZone,
        @DefaultValue("6") double weeklyHoursGoal,

        @DefaultValue("classpath:curriculum/curriculum.yaml")
        String curriculum,

        String claudeApiKey,
        @DefaultValue("claude-opus-5-6") String claudeModel,
        @DefaultValue("40") int claudeDailyMessages) {

    /** True when an API key is set, so the project guide can talk to Claude. */
    public boolean hasClaudeApiKey() {
        return claudeApiKey != null && !claudeApiKey.isBlank();
    }
}
