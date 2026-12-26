package app.learning.web;

import app.learning.review.Flashcard;
import app.learning.support.MarkdownRenderer;

/** A flashcard with its question and answer already turned into HTML. */
public record CardView(Flashcard card, String frontHtml, String backHtml) {

    static CardView of(Flashcard card, MarkdownRenderer markdown) {
        return card == null ? null : new CardView(card, markdown.render(card.front()), markdown.render(card.back()));
    }
}
