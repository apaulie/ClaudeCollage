package app.learning.content;

import java.util.List;
import java.util.Optional;

/**
 * Where {@link ContentLoader} reads from. Paths are relative to the curriculum folder,
 * such as {@code content/tools/lesson-01.md} or {@code scaffolds/java-maven-library.yaml}.
 * The app reads from the classpath; tests hand in files from memory.
 */
public interface ContentFiles {

    /** Every file under {@code content/} and {@code scaffolds/}. */
    List<String> list();

    Optional<String> read(String path);
}
