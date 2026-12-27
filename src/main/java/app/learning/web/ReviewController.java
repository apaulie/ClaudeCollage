package app.learning.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import app.learning.review.Flashcard;
import app.learning.review.FlashcardRepository;
import app.learning.review.ReviewService;
import app.learning.review.fsrs.Rating;
import app.learning.support.MarkdownRenderer;

/**
 * The review session: show the question, reveal the answer, rate it.
 * Each step swaps only the card area with htmx.
 */
@Controller
public class ReviewController {

    private final ReviewService reviews;
    private final FlashcardRepository cards;
    private final MarkdownRenderer markdown;

    public ReviewController(ReviewService reviews, FlashcardRepository cards, MarkdownRenderer markdown) {
        this.reviews = reviews;
        this.cards = cards;
        this.markdown = markdown;
    }

    @GetMapping("/review")
    String review(Model model) {
        addCurrent(model);
        model.addAttribute("calendar", reviews.calendar(14));
        model.addAttribute("totalCards", cards.countAll());
        return "review";
    }

    @GetMapping("/review/{id}/answer")
    String answer(@PathVariable long id, Model model) {
        Flashcard card = cards.findById(id).orElseThrow(() -> NotFound.of("Card"));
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
            @RequestHeader(value = "HX-Request", required = false) String htmx,
            Model model) {
        Flashcard card = cards.findById(id).orElseThrow(() -> NotFound.of("Card"));
        reviews.rate(card, Rating.of(rating));
        if (htmx == null) {
            return "redirect:/review";
        }
        addCurrent(model);
        model.addAttribute("calendar", reviews.calendar(14));
        return "fragments/review-card :: rated";
    }

    private void addCurrent(Model model) {
        model.addAttribute("card", CardView.of(reviews.nextDue().orElse(null), markdown));
        model.addAttribute("revealed", false);
        model.addAttribute("dueNow", reviews.dueNow());
    }
}
