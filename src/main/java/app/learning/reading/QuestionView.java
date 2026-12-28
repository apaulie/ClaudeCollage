package app.learning.reading;

import java.util.List;

import app.learning.content.QuizQuestion;

/** A quiz question with its Markdown already turned into HTML, for the page. */
public record QuestionView(QuizQuestion question, String promptHtml, List<String> choicesHtml, String explainHtml) {

    public QuestionView {
        choicesHtml = List.copyOf(choicesHtml);
    }
}
