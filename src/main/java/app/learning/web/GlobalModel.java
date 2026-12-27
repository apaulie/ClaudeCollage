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

    /**
     * Reviews due now, for the badge in the top bar. Null (no badge) for htmx fragments,
     * which have no top bar, and for the sign-in page, where nobody is signed in yet.
     */
    @ModelAttribute("navDue")
    Integer navDue(HttpServletRequest request) {
        boolean isHtmxFragment = request.getHeader("HX-Request") != null;
        boolean signedOut = request.getUserPrincipal() == null;
        if (isHtmxFragment || signedOut) {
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
