package app.learning.writeup;

import java.util.List;

/** A group of questions under one heading, like "How to run it". */
public record FormSection(String title, List<Question> questions) {

    public static FormSection of(String title, Question... questions) {
        return new FormSection(title, List.of(questions));
    }
}
