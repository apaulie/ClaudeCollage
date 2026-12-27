package app.learning.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import app.learning.AppProperties;
import app.learning.practice.PracticeService;
import app.learning.progress.ProgressService;
import app.learning.review.ReviewService;

/** The home page: next lesson, reviews due and this week's hours. One screen, three cards. */
@Controller
public class TodayController {

    private final ProgressService progress;
    private final ReviewService reviews;
    private final PracticeService practice;
    private final AppProperties props;

    public TodayController(
            ProgressService progress, ReviewService reviews, PracticeService practice, AppProperties props) {
        this.progress = progress;
        this.reviews = reviews;
        this.practice = practice;
        this.props = props;
    }

    @GetMapping("/")
    String today(Model model) {
        int minutes = practice.minutesThisWeek();
        int goalMinutes = (int) Math.round(props.weeklyHoursGoal() * 60);
        model.addAttribute("next", progress.nextStep().orElse(null));
        model.addAttribute("dueNow", reviews.dueNow());
        model.addAttribute("calendar", reviews.calendar(7));
        model.addAttribute("weekMinutes", minutes);
        model.addAttribute("goalMinutes", goalMinutes);
        model.addAttribute("weekPercent", goalMinutes == 0 ? 0 : Math.min(100, 100 * minutes / goalMinutes));
        model.addAttribute("today", practice.today());
        return "today";
    }
}
