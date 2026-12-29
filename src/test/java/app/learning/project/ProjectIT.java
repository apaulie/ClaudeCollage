package app.learning.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;

@WithMockUser(username = "ap")
@Import(ProjectIT.FakeGuide.class)
class ProjectIT extends IntegrationTest {

    @Autowired
    RecordingGuideModel guide;

    @BeforeEach
    void forgetEarlierCalls() {
        guide.calls.clear();
    }

    @Test
    void theProjectPageShowsTheBriefSetupAndGuide() throws Exception {
        mvc.perform(get("/courses/dsa/project"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Interview kit")))
                .andExpect(content().string(Matchers.containsString("mkdir -p ~/projects/interview-kit")))
                .andExpect(content().string(Matchers.containsString("code .")))
                .andExpect(content().string(Matchers.containsString("Download the launcher")))
                .andExpect(content().string(Matchers.containsString("bash ~/Downloads/interview-kit-guide.sh")))
                .andExpect(content().string(Matchers.containsString("Or chat here")));
    }

    @Test
    void theLauncherDownloadsAsAScriptForTheChosenIde() throws Exception {
        mvc.perform(post("/courses/dsa/project/ide").with(csrf()).param("ide", "ZED"));

        String script = mvc.perform(get("/courses/dsa/project/launcher.sh"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", Matchers.containsString("interview-kit-guide.sh")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(script)
                .startsWith("#!/usr/bin/env bash")
                .contains("mkdir -p \"$project_folder/src/main/java/io/github/apaulie/interviewkit\"")
                .contains("nohup zed .")
                .contains("exec claude");
    }

    @Test
    void choosingAnIdeChangesTheOpenSteps() throws Exception {
        mvc.perform(post("/courses/dsa/project/ide").with(csrf()).param("ide", "INTELLIJ"))
                .andExpect(redirectedUrl("/courses/dsa/project#open-folder"));

        mvc.perform(get("/courses/dsa/project")).andExpect(content().string(Matchers.containsString("idea .")));
    }

    @Test
    void aMessageGoesToTheGuideWithTheProjectInItsInstructions() throws Exception {
        String html = mvc.perform(post("/courses/dsa/project/messages")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("text", "Where do I start?"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html).contains("Where do I start?").contains("Start with the Maven layout.");
        assertThat(guide.calls).hasSize(1);

        GuideCall call = guide.calls.get(0);
        assertThat(call.systemPrompt())
                .contains("Interview kit")
                .contains("The LRU cache")
                .contains("never write code")
                .contains("When AP drifts off topic");
        assertThat(call.conversation()).extracting(GuideMessage::body).containsExactly("Where do I start?");

        int saved = jdbc.sql("select count(*) from guide_message where course_id = 'dsa'")
                .query(Integer.class)
                .single();
        assertThat(saved).isEqualTo(2);
    }

    @Test
    void eachProjectHasItsOwnConversation() throws Exception {
        mvc.perform(post("/courses/dsa/project/messages").with(csrf()).param("text", "First"));
        mvc.perform(post("/courses/discrete-math/project/messages").with(csrf()).param("text", "Second"));

        assertThat(guide.calls.get(1).conversation())
                .extracting(GuideMessage::body)
                .containsExactly("Second");
    }

    @Test
    void startingOverClearsTheConversation() throws Exception {
        mvc.perform(post("/courses/dsa/project/messages").with(csrf()).param("text", "Hello"));
        mvc.perform(post("/courses/dsa/project/messages/clear").with(csrf()))
                .andExpect(redirectedUrl("/courses/dsa/project#guide"));

        int left = jdbc.sql("select count(*) from guide_message")
                .query(Integer.class)
                .single();
        assertThat(left).isZero();
    }

    @Test
    void anEmptyMessageIsNotSent() throws Exception {
        String html = mvc.perform(post("/courses/dsa/project/messages")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("text", "   "))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html).contains("The message is empty.");
        assertThat(guide.calls).isEmpty();
    }

    @Test
    void aCodeBlockInTheGuidesReplyNeverReachesThePageOrTheHistory() throws Exception {
        String html = mvc.perform(post("/courses/dsa/project/messages")
                        .with(csrf())
                        .header("HX-Request", "true")
                        .param("text", "Can you just write it?"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html)
                .doesNotContain("class LruCache")
                .contains("took it out")
                .contains("Good luck.");

        String saved = jdbc.sql("select body from guide_message where course_id = 'dsa' and role = 'ASSISTANT'")
                .query(String.class)
                .single();
        assertThat(saved).doesNotContain("class LruCache");
    }

    @Test
    void aProjectWithoutABriefSaysSo() throws Exception {
        mvc.perform(get("/courses/networking/project"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("isn't written yet")));
        mvc.perform(get("/courses/calculus/project")).andExpect(status().isNotFound());
    }

    record GuideCall(String systemPrompt, List<GuideMessage> conversation) {}

    /** Answers every message the same way and remembers what it was sent. */
    static class RecordingGuideModel implements GuideModel {

        final List<GuideCall> calls = new ArrayList<>();

        @Override
        public boolean isConfigured() {
            return true;
        }

        @Override
        public GuideReply reply(String systemPrompt, List<GuideMessage> conversation) {
            calls.add(new GuideCall(systemPrompt, List.copyOf(conversation)));

            String lastMessage = conversation.get(conversation.size() - 1).body();
            if (lastMessage.contains("just write it")) {
                return new GuideReply("Here it is:\n\n```java\nclass LruCache {}\n```\n\nGood luck.", false);
            }

            return new GuideReply("Start with the Maven layout.", false);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeGuide {

        @Bean
        @Primary
        RecordingGuideModel recordingGuideModel() {
            return new RecordingGuideModel();
        }
    }
}
