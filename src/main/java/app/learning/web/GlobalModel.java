package app.learning.web;

import java.time.ZoneId;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import app.learning.AppProperties;
import app.learning.curriculum.Curriculum;
import app.learning.review.ReviewService;

/** Values every page uses: the curriculum (for course names) and the current path (for the nav). */
@ControllerAdvice
public class GlobalModel {

    private final Curriculum curriculum;
    private final ReviewService reviews;
    private final ZoneId zone;

    public GlobalModel(Curriculum curriculum, ReviewService reviews, AppProperties props) {
        this.curriculum = curriculum;
        this.reviews = reviews;
        this.zone = props.timeZone();
    }

    @ModelAttribute("zone")
    ZoneId zone() {
        return zone;
    }

    /** Reviews due now, for the badge in the top bar. Skipped for htmx fragments. */
    @ModelAttribute("navDue")
    Integer navDue(HttpServletRequest request) {
        if (request.getHeader("HX-Request") != null || request.getUserPrincipal() == null) {
            return null;
        }
        return reviews.dueNow();
    }

    @ModelAttribute("curriculum")
    Curriculum curriculum() {
        return curriculum;
    }

    @ModelAttribute("currentPath")
    String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
