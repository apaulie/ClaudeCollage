package app.learning.web;

import app.learning.review.Flashcard;
import app.learning.support.MarkdownRenderer;

/** A flashcard with its question and answer already turned into HTML. */
public record CardView(Flashcard card, String frontHtml, String backHtml) {

    static CardView of(Flashcard card, MarkdownRenderer markdown) {
        String frontHtml = markdown.render(card.front());
        String backHtml = markdown.render(card.back());
        return new CardView(card, frontHtml, backHtml);
    }
}
