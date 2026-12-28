package app.learning.content;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import app.learning.curriculum.Curriculum;

@Configuration
public class ContentConfig {

    /** Loads every reading, quiz and project once at startup, and stops the app if one is wrong. */
    @Bean
    ContentLibrary contentLibrary(Curriculum curriculum) {
        return new ContentLoader(curriculum).load(new ClasspathContentFiles());
    }
}
