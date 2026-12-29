package app.learning.writeup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;

@Service
public class WriteupService {

    /** Generous, but stops a runaway paste from filling the database. */
    static final int MAX_ANSWER_LENGTH = 20_000;

    static final int MAX_NAME_LENGTH = 120;

    private final WriteupRepository writeups;
    private final Curriculum curriculum;
    private final Map<WriteupKind, WriteupForm> formByKind;

    public WriteupService(WriteupRepository writeups, Curriculum curriculum) {
        this.writeups = writeups;
        this.curriculum = curriculum;
        this.formByKind = Map.of(
                WriteupKind.README, new ReadmeForm(),
                WriteupKind.REVIEW, new ReviewForm(),
                WriteupKind.PORTFOLIO, new PortfolioForm());
    }

    public WriteupForm form(WriteupKind kind) {
        return formByKind.get(kind);
    }

    @Transactional
    public long create(String projectName, String courseId) {
        return writeups.insert(checkedName(projectName), courseIdOrNull(courseId));
    }

    @Transactional(readOnly = true)
    public Optional<Writeup> find(long id) {
        return writeups.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Writeup> all() {
        return writeups.findAll();
    }

    @Transactional
    public boolean rename(long id, String projectName) {
        return writeups.rename(id, checkedName(projectName));
    }

    @Transactional
    public boolean delete(long id) {
        return writeups.delete(id);
    }

    @Transactional(readOnly = true)
    public Answers answers(long writeupId, WriteupKind kind) {
        return new Answers(writeups.answers(writeupId, kind));
    }

    /**
     * Saves the answers posted from a form page. Fields are named "q." plus the question's key;
     * anything else, and any key the form doesn't ask, is ignored.
     */
    @Transactional
    public Answers save(long writeupId, WriteupKind kind, Map<String, String> postedFields) {
        Map<String, String> answerByQuestion = new HashMap<>();

        for (Question question : form(kind).questions()) {
            String posted = postedFields.get(question.fieldName());

            if (posted == null) {
                continue;
            }

            if (posted.length() > MAX_ANSWER_LENGTH) {
                throw new IllegalArgumentException("Answer too long for " + question.key());
            }

            answerByQuestion.put(question.key(), normalizeLineEndings(posted));
        }

        writeups.saveAnswers(writeupId, kind, answerByQuestion);
        return answers(writeupId, kind);
    }

    public List<AssembledText> assemble(Writeup writeup, WriteupKind kind, Answers answers) {
        return form(kind).assemble(writeup.projectName(), answers);
    }

    @Transactional(readOnly = true)
    public List<WriteupProgress> progress(long writeupId) {
        Map<WriteupKind, Integer> answeredByKind = writeups.answeredCounts(writeupId);
        List<WriteupProgress> progress = new ArrayList<>();

        for (WriteupKind kind : WriteupKind.values()) {
            int answered = answeredByKind.getOrDefault(kind, 0);
            int total = form(kind).questions().size();
            progress.add(new WriteupProgress(kind, answered, total));
        }

        return progress;
    }

    /** The course a write-up is tied to, for the breadcrumb on its pages. */
    public Optional<Course> courseOf(Writeup writeup) {
        if (writeup.courseId().isEmpty()) {
            return Optional.empty();
        }

        return curriculum.course(writeup.courseId().get());
    }

    private static String checkedName(String projectName) {
        String trimmed = projectName.strip();

        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("A write-up needs a project name");
        }

        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Project name too long");
        }

        return trimmed;
    }

    /** Null for "no course"; throws for an id that isn't in the curriculum. */
    private String courseIdOrNull(String courseId) {
        if (courseId == null || courseId.isBlank()) {
            return null;
        }

        Course course = curriculum
                .course(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown course " + courseId));
        return course.id();
    }

    private static String normalizeLineEndings(String text) {
        return text.replace("\r\n", "\n");
    }
}
