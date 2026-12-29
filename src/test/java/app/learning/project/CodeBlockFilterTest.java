package app.learning.project;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CodeBlockFilterTest {

    @Test
    void fencedBlocksAreReplacedWithANote() {
        String reply = "Here's the idea.\n\n```java\nclass LruCache {}\n```\n\nNow try it.";

        String filtered = CodeBlockFilter.removeCodeBlocks(reply);

        assertThat(filtered)
                .doesNotContain("class LruCache")
                .contains("Here's the idea.")
                .contains("Now try it.")
                .contains(CodeBlockFilter.REMOVED_NOTE);
    }

    @Test
    void tildeFencesAndUnclosedBlocksAreRemovedToo() {
        String reply = "First\n~~~\nsecret code\n~~~\nMiddle\n```\nnever closed";

        String filtered = CodeBlockFilter.removeCodeBlocks(reply);

        assertThat(filtered)
                .doesNotContain("secret code")
                .doesNotContain("never closed")
                .contains("Middle");
    }

    @Test
    void inlineCodeStays() {
        String reply = "Run `mvn test`, then look at `PriorityQueue`.";

        assertThat(CodeBlockFilter.removeCodeBlocks(reply)).isEqualTo(reply);
        assertThat(CodeBlockFilter.hasCodeBlock(reply)).isFalse();
    }

    @Test
    void aShorterFenceInsideALongerOneDoesNotCloseIt() {
        String reply = "````\n```\nstill inside\n```\n````\nAfter";

        String filtered = CodeBlockFilter.removeCodeBlocks(reply);

        assertThat(filtered).doesNotContain("still inside").endsWith("After");
    }
}
