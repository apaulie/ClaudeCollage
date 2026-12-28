package app.learning.reading;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.content.LessonContent;
import app.learning.content.QuestionKind;
import app.learning.content.Quiz;
import app.learning.content.QuizQuestion;
import app.learning.curriculum.Course;
import app.learning.progress.ProgressService;
import app.learning.review.ReviewService;

/**
 * Grades quizzes. After each quiz, every missed question becomes a review card (once), and
 * a pass marks the lesson done.
 */
@Service
public class QuizService {

    private final QuizAttemptRepository attempts;
    private final ReviewService reviews;
    private final ProgressService progress;
    private final Clock clock;

    public QuizService(QuizAttemptRepository attempts, ReviewService reviews, ProgressService progress, Clock clock) {
        this.attempts = attempts;
        this.reviews = reviews;
        this.progress = progress;
        this.clock = clock;
    }

    /**
     * Grades one quiz. {@code answersByQuestionId} holds what the form sent for each question:
     * choice indexes for choice and multi questions, the typed text for short ones.
     */
    @Transactional
    public QuizResult grade(Course course, LessonContent lesson, Map<String, List<String>> answersByQuestionId) {
        Quiz quiz = lesson.quiz();
        List<QuestionResult> questionResults = new ArrayList<>();
        int cardsAdded = 0;

        for (QuizQuestion question : quiz.questions()) {
            List<String> submittedValues = answersByQuestionId.getOrDefault(question.id(), List.of());
            boolean correct = question.isCorrect(submittedValues);
            questionResults.add(new QuestionResult(question, submittedValues, correct));

            if (!correct) {
                boolean added = addReviewCard(lesson, question);
                if (added) {
                    cardsAdded++;
                }
            }
        }

        QuizResult result = new QuizResult(questionResults, quiz.rightAnswersToPass(), cardsAdded);
        attempts.insert(
                course.id(),
                lesson.lessonIndex(),
                result.correctCount(),
                result.questionCount(),
                result.passed(),
                clock.instant());

        if (result.passed()) {
            progress.markLessonDone(course, lesson.lessonIndex());
        }

        return result;
    }

    @Transactional(readOnly = true)
    public Optional<QuizAttempt> bestAttempt(String courseId, int lessonIndex) {
        return attempts.findBest(courseId, lessonIndex);
    }

    @Transactional(readOnly = true)
    public Map<Integer, QuizAttempt> bestAttemptsByLesson(String courseId) {
        return attempts.findBestByLesson(courseId);
    }

    /** The card for a missed question: the question on the front, the answer and the reason on the back. */
    private boolean addReviewCard(LessonContent lesson, QuizQuestion question) {
        String sourceKey = "quiz:" + lesson.courseId() + ":" + lesson.lessonIndex() + ":" + question.id();

        StringBuilder front = new StringBuilder(question.prompt().strip());
        if (question.kind() != QuestionKind.SHORT) {
            front.append("\n\n");
            for (String choice : question.choices()) {
                front.append("- ").append(choice).append('\n');
            }
        }

        String back = "**Answer:** " + question.correctAnswerText() + "\n\n"
                + question.explain().strip();
        return reviews.addCardOnce(lesson.courseId(), sourceKey, front.toString(), back);
    }
}
