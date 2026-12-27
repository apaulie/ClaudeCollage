package app.learning.practice;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

/** What the practice form posts. */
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

    public static PracticeForm from(PracticeEntry e) {
        PracticeForm f = new PracticeForm();
        f.courseId = e.courseId();
        f.title = e.title();
        f.answerMd = e.answerMd();
        f.feedbackMd = e.feedbackMd();
        f.minutes = e.minutes();
        f.practicedOn = e.practicedOn();
        return f;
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
        this.feedbackMd = feedbackMd == null ? "" : feedbackMd;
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
