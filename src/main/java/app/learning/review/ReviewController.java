package app.learning.review;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import app.learning.review.fsrs.Rating;
import app.learning.support.MarkdownRenderer;
import app.learning.web.NotFound;

/**
 * The review session: show the question, reveal the answer, rate it.
 * Each step swaps only the card area with htmx.
 */
@Controller
public class ReviewController {

    private final ReviewService reviews;
    private final MarkdownRenderer markdown;

    public ReviewController(ReviewService reviews, MarkdownRenderer markdown) {
        this.reviews = reviews;
        this.markdown = markdown;
    }

    @GetMapping("/review")
    String review(Model model) {
        addCurrent(model);
        model.addAttribute("calendar", reviews.calendar(14));
        model.addAttribute("totalCards", reviews.cardCount());
        return "review";
    }

    @GetMapping("/review/{id}/answer")
    String answer(@PathVariable long id, Model model) {
        Flashcard card = findCard(id);
        model.addAttribute("card", CardView.of(card, markdown));
        model.addAttribute("revealed", true);
        model.addAttribute("intervals", reviews.intervalPreview(card));
        model.addAttribute("ratings", Rating.values());
        model.addAttribute("dueNow", reviews.dueNow());
        return "fragments/review-card :: card";
    }

    @PostMapping("/review/{id}")
    String rate(
            @PathVariable long id,
            @RequestParam int rating,
            @RequestHeader(value = "HX-Request", required = false) String htmxHeader,
            Model model) {
        Flashcard card = findCard(id);
        reviews.rate(card, Rating.of(rating));

        // The HX-Request header is missing (null) unless htmx sent the request.
        boolean sentByHtmx = htmxHeader != null;
        if (!sentByHtmx) {
            return "redirect:/review";
        }

        addCurrent(model);
        model.addAttribute("calendar", reviews.calendar(14));
        return "fragments/review-card :: rated";
    }

    private void addCurrent(Model model) {
        // The template reads a null card as "nothing is due".
        CardView nextCard =
                reviews.nextDue().map(card -> CardView.of(card, markdown)).orElse(null);

        model.addAttribute("card", nextCard);
        model.addAttribute("revealed", false);
        model.addAttribute("dueNow", reviews.dueNow());
    }

    private Flashcard findCard(long id) {
        return reviews.find(id).orElseThrow(() -> NotFound.of("Card"));
    }
}
