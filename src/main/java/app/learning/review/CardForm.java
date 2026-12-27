package app.learning.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What the flashcard form posts.
 *
 * <p>Spring creates the form empty and then fills it from the request, so the fields
 * start unset; validation rejects the form if the question or answer stays empty.
 */
public class CardForm {

    private String courseId;

    @NotBlank(message = "Write the question")
    @Size(max = 20_000)
    private String front;

    @NotBlank(message = "Write the answer")
    @Size(max = 20_000)
    private String back;

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getFront() {
        return front;
    }

    public void setFront(String front) {
        this.front = front;
    }

    public String getBack() {
        return back;
    }

    public void setBack(String back) {
        this.back = back;
    }
}
