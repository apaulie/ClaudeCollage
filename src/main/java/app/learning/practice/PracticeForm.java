package app.learning.practice;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * What the practice form posts.
 *
 * <p>Spring creates the form empty and then fills it from the request, so the fields
 * without a default start unset; validation rejects the form if a required one stays empty.
 */
public class PracticeForm {

    private String courseId;

    @NotBlank(message = "Give the entry a title")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Write your answer")
    @Size(max = 100_000)
    private String answerMd;

    @Size(max = 100_000)
    private String feedbackMd = "";

    @Min(0)
    @Max(1440)
    private int minutes;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate practicedOn;

    public static PracticeForm from(PracticeEntry entry) {
        PracticeForm form = new PracticeForm();
        form.courseId = entry.courseId();
        form.title = entry.title();
        form.answerMd = entry.answerMd();
        form.feedbackMd = entry.feedbackMd();
        form.minutes = entry.minutes();
        form.practicedOn = entry.practicedOn();
        return form;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAnswerMd() {
        return answerMd;
    }

    public void setAnswerMd(String answerMd) {
        this.answerMd = answerMd;
    }

    public String getFeedbackMd() {
        return feedbackMd;
    }

    public void setFeedbackMd(String feedbackMd) {
        // An empty feedback box can post nothing at all; store that as empty text.
        if (feedbackMd == null) {
            this.feedbackMd = "";
            return;
        }

        this.feedbackMd = feedbackMd;
    }

    public int getMinutes() {
        return minutes;
    }

    public void setMinutes(int minutes) {
        this.minutes = minutes;
    }

    public LocalDate getPracticedOn() {
        return practicedOn;
    }

    public void setPracticedOn(LocalDate practicedOn) {
        this.practicedOn = practicedOn;
    }
}
