package app.learning.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import app.learning.review.Flashcard;
import app.learning.review.FlashcardRepository;
import app.learning.review.ReviewService;
import app.learning.support.MarkdownRenderer;

/** Adding, editing and deleting flashcards. */
@Controller
public class CardController {

    private final FlashcardRepository cards;
    private final ReviewService reviews;
    private final MarkdownRenderer markdown;

    public CardController(FlashcardRepository cards, ReviewService reviews, MarkdownRenderer markdown) {
        this.cards = cards;
        this.reviews = reviews;
        this.markdown = markdown;
    }

    @GetMapping("/cards")
    String list(@RequestParam(required = false) String course, Model model) {
        String courseFilter = blankToNull(course);

        CardForm form = new CardForm();
        form.setCourseId(course);

        model.addAttribute("form", form);
        model.addAttribute("cards", views(courseFilter));
        model.addAttribute("filter", courseFilter);
        return "cards/list";
    }

    @PostMapping("/cards")
    String create(
            @Valid @ModelAttribute("form") CardForm form, BindingResult errors, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            model.addAttribute("cards", views(null));
            return "cards/list";
        }

        reviews.create(form.getCourseId(), form.getFront(), form.getBack());
        flash.addFlashAttribute("message", "Card added. It's due for review now.");

        // Go back to the list the card was added from: one course's cards, or all of them.
        String courseId = blankToNull(form.getCourseId());
        if (courseId == null) {
            return "redirect:/cards";
        }

        return "redirect:/cards?course=" + courseId;
    }

    @GetMapping("/cards/{id}/edit")
    String edit(@PathVariable long id, Model model) {
        Flashcard card = find(id);

        CardForm form = new CardForm();
        form.setCourseId(card.courseId());
        form.setFront(card.front());
        form.setBack(card.back());

        model.addAttribute("card", card);
        model.addAttribute("form", form);
        return "cards/edit";
    }

    @PostMapping("/cards/{id}")
    String update(
            @PathVariable long id,
            @Valid @ModelAttribute("form") CardForm form,
            BindingResult errors,
            Model model,
            RedirectAttributes flash) {
        Flashcard card = find(id);
        if (errors.hasErrors()) {
            model.addAttribute("card", card);
            return "cards/edit";
        }

        reviews.update(id, form.getCourseId(), form.getFront(), form.getBack());
        flash.addFlashAttribute("message", "Card saved.");
        return "redirect:/cards";
    }

    @PostMapping("/cards/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        boolean deleted = cards.delete(id);
        if (!deleted) {
            throw NotFound.of("Card");
        }

        flash.addFlashAttribute("message", "Card deleted.");
        return "redirect:/cards";
    }

    /** Cards with their text rendered. A null {@code courseId} means cards from every course. */
    private List<CardView> views(String courseId) {
        return cards.findAll(courseId).stream()
                .map(card -> CardView.of(card, markdown))
                .toList();
    }

    private Flashcard find(long id) {
        return cards.findById(id).orElseThrow(() -> NotFound.of("Card"));
    }

    /** The course filter is optional: a missing or blank value means "every course" (null). */
    private static String blankToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        return text;
    }
}
