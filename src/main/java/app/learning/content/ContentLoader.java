package app.learning.content;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import app.learning.curriculum.Course;
import app.learning.curriculum.Curriculum;

/**
 * Reads the lesson, quiz, project and scaffold files and checks them against the curriculum
 * and the rules in {@code docs/content-format.md}. Every problem is collected, so one
 * startup lists them all.
 */
public final class ContentLoader {

    private static final Pattern CONTENT_FILE = Pattern.compile("content/([^/]+)/([^/]+)");
    private static final Pattern LESSON_FILE = Pattern.compile("lesson-(\\d{2})\\.(md|yaml)");
    private static final Pattern SCAFFOLD_FILE = Pattern.compile("scaffolds/([a-z0-9-]+)\\.yaml");
    private static final Pattern QUESTION_ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    private static final Pattern FOLDER_NAME = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    /** A relative path of plain names: letters, digits, dots, dashes and underscores, no "..". */
    private static final Pattern RELATIVE_FOLDER =
            Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]*(/[A-Za-z0-9_][A-Za-z0-9_.-]*)*");

    private static final String PROJECT_FILE = "project.yaml";
    private static final int MIN_QUESTIONS = 5;
    private static final int MAX_QUESTIONS = 12;
    private static final int MIN_CHOICES = 2;
    private static final int MAX_CHOICES = 6;

    private final YAMLMapper mapper = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final Curriculum curriculum;

    public ContentLoader(Curriculum curriculum) {
        this.curriculum = curriculum;
    }

    public ContentLibrary load(ContentFiles files) {
        List<String> problems = new ArrayList<>();

        Map<String, RawScaffold> scaffoldsByName = new HashMap<>();
        Set<LessonKey> lessonKeys = new LinkedHashSet<>();
        Set<String> coursesWithProjectFile = new LinkedHashSet<>();

        for (String path : files.list()) {
            sortFile(path, files, scaffoldsByName, lessonKeys, coursesWithProjectFile, problems);
        }

        Map<String, Map<Integer, LessonContent>> lessonsByCourse = new HashMap<>();
        for (LessonKey key : lessonKeys) {
            readLesson(key, files, problems)
                    .ifPresent(lesson -> lessonsByCourse
                            .computeIfAbsent(key.courseId(), newCourseId -> new HashMap<>())
                            .put(key.lessonIndex(), lesson));
        }

        Map<String, ProjectBrief> projectsByCourse = new HashMap<>();
        for (String courseId : coursesWithProjectFile) {
            readProject(courseId, files, scaffoldsByName, problems)
                    .ifPresent(project -> projectsByCourse.put(courseId, project));
        }

        if (!problems.isEmpty()) {
            throw new ContentException(problems);
        }

        return new ContentLibrary(lessonsByCourse, projectsByCourse);
    }

    /** Works out what one file is, and adds a problem if it doesn't belong. */
    private void sortFile(
            String path,
            ContentFiles files,
            Map<String, RawScaffold> scaffoldsByName,
            Set<LessonKey> lessonKeys,
            Set<String> coursesWithProjectFile,
            List<String> problems) {
        Matcher scaffoldMatcher = SCAFFOLD_FILE.matcher(path);
        if (scaffoldMatcher.matches()) {
            readYaml(path, files, RawScaffold.class, problems)
                    .ifPresent(scaffold -> scaffoldsByName.put(scaffoldMatcher.group(1), scaffold));
            return;
        }

        Matcher contentMatcher = CONTENT_FILE.matcher(path);
        if (!contentMatcher.matches()) {
            problems.add(path + ": not a lesson, project or scaffold file");
            return;
        }

        String courseId = contentMatcher.group(1);
        String fileName = contentMatcher.group(2);

        Optional<Course> course = curriculum.course(courseId);
        if (course.isEmpty()) {
            problems.add(path + ": there is no course '" + courseId + "' in the curriculum");
            return;
        }

        if (fileName.equals(PROJECT_FILE)) {
            coursesWithProjectFile.add(courseId);
            return;
        }

        Matcher lessonMatcher = LESSON_FILE.matcher(fileName);
        if (!lessonMatcher.matches()) {
            problems.add(path + ": expected lesson-NN.md, lesson-NN.yaml or project.yaml");
            return;
        }

        int lessonIndex = Integer.parseInt(lessonMatcher.group(1));
        if (!course.get().hasLesson(lessonIndex)) {
            problems.add(path + ": course '" + courseId + "' has no lesson " + lessonIndex);
            return;
        }

        lessonKeys.add(new LessonKey(courseId, lessonIndex));
    }

    private Optional<LessonContent> readLesson(LessonKey key, ContentFiles files, List<String> problems) {
        String basePath = "content/" + key.courseId() + "/lesson-" + String.format("%02d", key.lessonIndex());
        String readingPath = basePath + ".md";
        String quizPath = basePath + ".yaml";

        Optional<String> reading = files.read(readingPath);
        if (reading.isEmpty() || reading.get().isBlank()) {
            problems.add(readingPath + ": missing or empty (its .yaml file needs a reading beside it)");
        }

        Optional<RawLessonFile> rawLesson = readYaml(quizPath, files, RawLessonFile.class, problems);
        if (files.read(quizPath).isEmpty()) {
            problems.add(quizPath + ": missing (every reading needs its quiz file)");
        }

        if (reading.isEmpty() || rawLesson.isEmpty()) {
            return Optional.empty();
        }

        int problemsBefore = problems.size();
        LessonContent lesson = toLesson(key, reading.get(), rawLesson.get(), quizPath, problems);
        boolean foundNewProblems = problems.size() > problemsBefore;
        if (foundNewProblems) {
            return Optional.empty();
        }

        return Optional.of(lesson);
    }

    private LessonContent toLesson(
            LessonKey key, String reading, RawLessonFile raw, String path, List<String> problems) {
        if (isBlank(raw.summary())) {
            problems.add(path + ": needs a summary");
        }

        int minutes = 0;
        if (raw.minutes() == null || raw.minutes() < 1) {
            problems.add(path + ": needs minutes of 1 or more");
        } else {
            minutes = raw.minutes();
        }

        List<Source> sources = new ArrayList<>();
        for (RawSource rawSource : listOrEmpty(raw.sources())) {
            if (isBlank(rawSource.name())) {
                problems.add(path + ": a source has no name");
            } else {
                sources.add(new Source(rawSource.name().strip(), rawSource.note()));
            }
        }

        Quiz quiz = toQuiz(raw.quiz(), path, problems);
        return new LessonContent(key.courseId(), key.lessonIndex(), reading, raw.summary(), minutes, sources, quiz);
    }

    private static Quiz toQuiz(RawQuiz rawQuiz, String path, List<String> problems) {
        if (rawQuiz == null) {
            problems.add(path + ": needs a quiz");
            return new Quiz(Quiz.DEFAULT_PASS_PERCENT, List.of());
        }

        int passPercent = Quiz.DEFAULT_PASS_PERCENT;
        if (rawQuiz.passPercent() != null) {
            passPercent = rawQuiz.passPercent();
        }

        if (passPercent < 1 || passPercent > 100) {
            problems.add(path + ": passPercent must be between 1 and 100");
        }

        List<RawQuestion> rawQuestions = listOrEmpty(rawQuiz.questions());
        if (rawQuestions.size() < MIN_QUESTIONS || rawQuestions.size() > MAX_QUESTIONS) {
            problems.add(path + ": a quiz needs " + MIN_QUESTIONS + " to " + MAX_QUESTIONS + " questions, not "
                    + rawQuestions.size());
        }

        List<QuizQuestion> questions = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (RawQuestion rawQuestion : rawQuestions) {
            toQuestion(rawQuestion, path, seenIds, problems).ifPresent(questions::add);
        }

        return new Quiz(passPercent, questions);
    }

    private static Optional<QuizQuestion> toQuestion(
            RawQuestion raw, String path, Set<String> seenIds, List<String> problems) {
        String id = raw.id();
        if (id == null || !QUESTION_ID.matcher(id).matches()) {
            problems.add(path + ": question id '" + id + "' must be lowercase letters, digits and dashes");
            return Optional.empty();
        }

        String where = path + ", question '" + id + "'";
        if (!seenIds.add(id)) {
            problems.add(where + ": the id is used twice");
        }

        if (isBlank(raw.prompt())) {
            problems.add(where + ": needs a prompt");
        }

        if (isBlank(raw.explain())) {
            problems.add(where + ": needs an explain");
        }

        Optional<QuestionKind> kind = parseKind(raw.kind());
        if (kind.isEmpty()) {
            problems.add(where + ": kind must be choice, multi or short");
            return Optional.empty();
        }

        List<String> choices = listOrEmpty(raw.choices());
        List<Integer> answer = listOrEmpty(raw.answer());
        List<String> accept = listOrEmpty(raw.accept());

        if (kind.get() == QuestionKind.SHORT) {
            checkShortQuestion(where, choices, answer, accept, problems);
        } else {
            checkChoiceQuestion(where, kind.get(), choices, answer, accept, problems);
        }

        QuizQuestion question =
                new QuizQuestion(id, kind.get(), raw.prompt(), choices, new HashSet<>(answer), accept, raw.explain());
        return Optional.of(question);
    }

    private static void checkShortQuestion(
            String where, List<String> choices, List<Integer> answer, List<String> accept, List<String> problems) {
        boolean hasAcceptedAnswer = accept.stream().anyMatch(text -> !isBlank(text));
        if (!hasAcceptedAnswer) {
            problems.add(where + ": a short question needs at least one accept answer");
        }

        if (!choices.isEmpty() || !answer.isEmpty()) {
            problems.add(where + ": a short question takes accept, not choices or answer");
        }
    }

    private static void checkChoiceQuestion(
            String where,
            QuestionKind kind,
            List<String> choices,
            List<Integer> answer,
            List<String> accept,
            List<String> problems) {
        if (choices.size() < MIN_CHOICES || choices.size() > MAX_CHOICES) {
            problems.add(where + ": needs " + MIN_CHOICES + " to " + MAX_CHOICES + " choices");
        }

        boolean answerOutOfRange =
                answer.stream().anyMatch(index -> index == null || index < 0 || index >= choices.size());
        if (answerOutOfRange) {
            problems.add(where + ": an answer points at a choice that doesn't exist (choices count from 0)");
        }

        if (kind == QuestionKind.CHOICE && answer.size() != 1) {
            problems.add(where + ": a choice question needs exactly one answer");
        }

        if (kind == QuestionKind.MULTI && answer.isEmpty()) {
            problems.add(where + ": a multi question needs at least one answer");
        }

        if (!accept.isEmpty()) {
            problems.add(where + ": accept is only for short questions");
        }
    }

    private Optional<ProjectBrief> readProject(
            String courseId, ContentFiles files, Map<String, RawScaffold> scaffoldsByName, List<String> problems) {
        String path = "content/" + courseId + "/" + PROJECT_FILE;
        Optional<RawProject> rawProject = readYaml(path, files, RawProject.class, problems);
        if (rawProject.isEmpty()) {
            return Optional.empty();
        }

        RawProject raw = rawProject.get();
        int problemsBefore = problems.size();

        boolean courseHasProject =
                curriculum.course(courseId).map(Course::hasProject).orElse(false);
        if (!courseHasProject) {
            problems.add(path + ": course '" + courseId + "' has no project in the curriculum");
        }

        for (String field : List.of("title", "summary", "language", "scaffold", "folder")) {
            if (isBlank(raw.field(field))) {
                problems.add(path + ": needs " + field);
            }
        }

        if (!isBlank(raw.folder()) && !FOLDER_NAME.matcher(raw.folder()).matches()) {
            problems.add(path + ": folder must be lowercase letters, digits and dashes");
        }

        List<Milestone> milestones = new ArrayList<>();
        for (RawMilestone rawMilestone : listOrEmpty(raw.milestones())) {
            if (isBlank(rawMilestone.title())) {
                problems.add(path + ": a milestone has no title");
            } else {
                milestones.add(new Milestone(rawMilestone.title().strip(), rawMilestone.detail()));
            }
        }

        if (milestones.isEmpty()) {
            problems.add(path + ": needs at least one milestone");
        }

        RawScaffold rawScaffold = scaffoldsByName.get(raw.scaffold());
        if (!isBlank(raw.scaffold()) && rawScaffold == null) {
            problems.add(path + ": there is no scaffold '" + raw.scaffold() + "' in curriculum/scaffolds/");
        }

        boolean foundNewProblems = problems.size() > problemsBefore;
        if (foundNewProblems) {
            return Optional.empty();
        }

        Scaffold scaffold = fillIn(raw.scaffold(), rawScaffold, raw.folder(), problems);
        ProjectBrief brief = new ProjectBrief(
                courseId,
                raw.title().strip(),
                raw.summary().strip(),
                raw.language().strip(),
                scaffold,
                raw.folder(),
                listOrEmpty(raw.goals()),
                milestones,
                listOrEmpty(raw.outOfScope()));
        return Optional.of(brief);
    }

    /** The scaffold with {{folder}} and {{package}} replaced for one project. */
    private static Scaffold fillIn(String name, RawScaffold raw, String folder, List<String> problems) {
        String javaPackage = javaPackageFor(folder);

        List<ScaffoldStep> steps = new ArrayList<>();
        for (RawStep rawStep : listOrEmpty(raw.steps())) {
            if (isBlank(rawStep.title())) {
                problems.add("scaffolds/" + name + ".yaml: a step has no title");
                continue;
            }

            ScaffoldStep step = new ScaffoldStep(
                    replacePlaceholders(rawStep.title(), folder, javaPackage),
                    replacePlaceholders(rawStep.explain(), folder, javaPackage),
                    replacePlaceholders(rawStep.commands(), folder, javaPackage));
            steps.add(step);
        }

        List<String> folders = new ArrayList<>();
        for (String rawFolder : listOrEmpty(raw.folders())) {
            String relativeFolder =
                    replacePlaceholders(rawFolder, folder, javaPackage).strip();

            boolean safe = RELATIVE_FOLDER.matcher(relativeFolder).matches() && !relativeFolder.contains("..");
            if (safe) {
                folders.add(relativeFolder);
            } else {
                problems.add("scaffolds/" + name + ".yaml: folder '" + rawFolder
                        + "' must be a relative path of plain names, with no .. or spaces");
            }
        }

        String tree = replacePlaceholders(raw.tree(), folder, javaPackage);
        return new Scaffold(name, raw.title(), tree, folders, steps);
    }

    /** "proof-notebook" becomes "io.github.apaulie.proofnotebook". */
    static String javaPackageFor(String folder) {
        String lettersAndDigits = folder.replaceAll("[^a-z0-9]", "");
        return "io.github.apaulie." + lettersAndDigits;
    }

    private static String replacePlaceholders(String text, String folder, String javaPackage) {
        if (text == null) {
            return "";
        }

        String javaPackagePath = javaPackage.replace('.', '/');
        return text.replace("{{folder}}", folder)
                .replace("{{packagePath}}", javaPackagePath)
                .replace("{{package}}", javaPackage);
    }

    private <T> Optional<T> readYaml(String path, ContentFiles files, Class<T> type, List<String> problems) {
        Optional<String> text = files.read(path);
        if (text.isEmpty()) {
            return Optional.empty();
        }

        T value;
        try {
            value = mapper.readValue(text.get(), type);
        } catch (JacksonException readError) {
            problems.add(path + ": " + readError.getOriginalMessage());
            return Optional.empty();
        }

        // Jackson returns null for an empty file.
        if (value == null) {
            problems.add(path + ": the file is empty");
            return Optional.empty();
        }

        return Optional.of(value);
    }

    private static Optional<QuestionKind> parseKind(String kind) {
        if (kind == null) {
            return Optional.empty();
        }

        for (QuestionKind candidate : QuestionKind.values()) {
            if (candidate.name().equalsIgnoreCase(kind.strip())) {
                return Optional.of(candidate);
            }
        }

        return Optional.empty();
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private static <T> List<T> listOrEmpty(List<T> list) {
        if (list == null) {
            return List.of();
        }

        return list;
    }

    /** One lesson that has files: the course id and the lesson number. */
    private record LessonKey(String courseId, int lessonIndex) {}

    // The records below are the YAML files as written, before any checks. Missing fields are null.

    record RawLessonFile(String summary, Integer minutes, List<RawSource> sources, RawQuiz quiz) {}

    record RawSource(String name, String note) {}

    record RawQuiz(Integer passPercent, List<RawQuestion> questions) {}

    record RawQuestion(
            String id,
            String kind,
            String prompt,
            List<String> choices,
            List<Integer> answer,
            List<String> accept,
            String explain) {}

    record RawProject(
            String title,
            String summary,
            String language,
            String scaffold,
            String folder,
            List<String> goals,
            List<RawMilestone> milestones,
            List<String> outOfScope) {

        /** A required text field by name, for the "needs ..." check. */
        String field(String name) {
            return switch (name) {
                case "title" -> title;
                case "summary" -> summary;
                case "language" -> language;
                case "scaffold" -> scaffold;
                default -> folder;
            };
        }
    }

    record RawMilestone(String title, String detail) {}

    record RawScaffold(String title, String tree, List<String> folders, List<RawStep> steps) {}

    record RawStep(String title, String explain, String commands) {}
}
