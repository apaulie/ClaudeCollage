package app.learning.content;

import java.util.List;

/**
 * Everything the app shows for one lesson: the reading (Markdown), what it draws on, and its quiz.
 *
 * @param courseId    the course id from {@code curriculum.yaml}
 * @param lessonIndex the lesson number, counting from 1
 * @param markdown    the reading itself
 * @param summary     one sentence on what the lesson teaches
 * @param minutes     rough time for the reading and its exercises
 * @param sources     the material the reading draws on, by name
 * @param quiz        the questions after the reading
 */
public record LessonContent(
        String courseId,
        int lessonIndex,
        String markdown,
        String summary,
        int minutes,
        List<Source> sources,
        Quiz quiz) {

    public LessonContent {
        sources = List.copyOf(sources);
    }
}
