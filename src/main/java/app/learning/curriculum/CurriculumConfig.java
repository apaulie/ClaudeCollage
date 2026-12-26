package app.learning.curriculum;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import app.learning.AppProperties;

@Configuration
public class CurriculumConfig {

    /**
     * Loads the curriculum once at startup. Point {@code APP_CURRICULUM} at a file
     * (for example {@code file:/config/curriculum.yaml}) to edit it without rebuilding.
     */
    @Bean
    Curriculum curriculum(AppProperties props, ResourceLoader resources) throws IOException {
        Resource resource = resources.getResource(props.curriculum());
        if (!resource.exists()) {
            throw new IllegalStateException("No curriculum file at " + props.curriculum());
        }
        return new CurriculumLoader().load(resource.getInputStream(), props.curriculum());
    }
}
