package app.learning.content;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;

/** Lesson, project and scaffold files packed into the app under {@code curriculum/}. */
final class ClasspathContentFiles implements ContentFiles {

    private static final String ROOT = "curriculum/";
    private static final List<String> FOLDERS = List.of("content/", "scaffolds/");

    private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    @Override
    public List<String> list() {
        List<String> paths = new ArrayList<>();

        for (String folder : FOLDERS) {
            for (Resource resource : resourcesUnder(folder)) {
                relativePath(resource).ifPresent(paths::add);
            }
        }

        return paths.stream().sorted().toList();
    }

    @Override
    public Optional<String> read(String path) {
        Resource resource = resolver.getResource("classpath:" + ROOT + path);
        if (!resource.exists()) {
            return Optional.empty();
        }

        try (InputStream in = resource.getInputStream()) {
            return Optional.of(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException readError) {
            throw new UncheckedIOException("Could not read " + path, readError);
        }
    }

    private Resource[] resourcesUnder(String folder) {
        try {
            return resolver.getResources("classpath*:" + ROOT + folder + "**/*.*");
        } catch (IOException listError) {
            throw new UncheckedIOException("Could not list " + ROOT + folder, listError);
        }
    }

    /** "content/tools/lesson-01.md" from a resource's URL, or empty for something that isn't a file. */
    private static Optional<String> relativePath(Resource resource) {
        String url;
        try {
            url = resource.getURL().toString();
        } catch (IOException urlError) {
            return Optional.empty();
        }

        int rootStart = url.lastIndexOf(ROOT);
        if (rootStart < 0 || url.endsWith("/")) {
            return Optional.empty();
        }

        return Optional.of(url.substring(rootStart + ROOT.length()));
    }
}
