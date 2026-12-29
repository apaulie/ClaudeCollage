package app.learning.writeup;

import java.util.ArrayList;
import java.util.List;

/** The questions for one write-up, and how its answers turn into finished text. */
public interface WriteupForm {

    WriteupKind kind();

    /** A sentence or two shown above the questions. */
    String introduction();

    List<FormSection> sections();

    /** Builds the finished text from the answers. The same answers always give the same text. */
    List<AssembledText> assemble(String projectName, Answers answers);

    default List<Question> questions() {
        List<Question> all = new ArrayList<>();

        for (FormSection section : sections()) {
            all.addAll(section.questions());
        }

        return all;
    }
}
