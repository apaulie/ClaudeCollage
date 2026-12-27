package app.learning.today;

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

        // The template reads a null next step as "the whole plan is done".
        model.addAttribute("next", progress.nextStep().orElse(null));
        model.addAttribute("dueNow", reviews.dueNow());
        model.addAttribute("calendar", reviews.calendar(7));
        model.addAttribute("weekMinutes", minutes);
        model.addAttribute("goalMinutes", goalMinutes);
        model.addAttribute("weekPercent", weekPercent(minutes, goalMinutes));
        model.addAttribute("today", practice.today());
        return "today";
    }

    /** Share of the weekly goal done, from 0 to 100. A goal of 0 shows as 0%. */
    private static int weekPercent(int minutes, int goalMinutes) {
        if (goalMinutes == 0) {
            return 0;
        }

        int percent = 100 * minutes / goalMinutes;
        return Math.min(100, percent);
    }
}
