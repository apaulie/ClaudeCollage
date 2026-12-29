package app.learning;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import app.learning.security.LoginAttempts;

/** Runs the whole app against a real PostgreSQL; each test starts with empty tables. */
@SpringBootTest(properties = {"app.username=ap", "app.password=test-password"})
@AutoConfigureMockMvc
@Import(TestDatabase.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    protected LoginAttempts loginAttempts;

    @BeforeEach
    void cleanDatabase() {
        jdbc.sql("truncate completion, review_log, flashcard, practice_entry, quiz_attempt, guide_message, app_setting,"
                        + " writeup, writeup_answer"
                        + " restart identity cascade")
                .update();
        loginAttempts.reset();
    }
}
