package com.gmail.nossr50.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class YamlCommentRepairTest {
    @Test
    void collapseRepeatedCommentsShouldKeepOneCopyOfARepeatedBlock() {
        // Given - a comment block written three times in front of its key
        final String block = "# Settings for mining\n#  more text\n";
        final String yaml = "Mining:\n" + block.repeat(3) + "    Enabled: true\n";

        // When - the document is repaired
        final String repaired = YamlCommentRepair.collapseRepeatedComments(yaml);

        // Then - the block is there once
        assertThat(repaired).isEqualTo("Mining:\n" + block + "    Enabled: true\n");
    }

    @Test
    void collapseRepeatedCommentsShouldCollapseOneLineCommentRepeatedManyTimes() {
        // Given - one comment line duplicated by several saves
        final String yaml = "# Enables it\n".repeat(50) + "Enabled: true\n";

        // When / Then - one line is left
        assertThat(YamlCommentRepair.collapseRepeatedComments(yaml))
                .isEqualTo("# Enables it\nEnabled: true\n");
    }

    @Test
    void collapseRepeatedCommentsShouldLeaveDistinctCommentsAndBannersAlone() {
        // Given - ordinary comments, including a banner made of two identical lines
        final String yaml = "#####\n#####\n# Section A\n\n# Section B\nA: 1\n# note\nB: 2\n";

        // When - the document is repaired
        final String repaired = YamlCommentRepair.collapseRepeatedComments(yaml);

        // Then - nothing changed
        assertThat(repaired).isSameAs(yaml);
    }

    @Test
    void collapseRepeatedCommentsShouldNotTouchValues() {
        // Given - identical values on consecutive lines
        final String yaml = "List:\n    - a\n    - a\n    - a\n";

        // When / Then - values are not comments
        assertThat(YamlCommentRepair.collapseRepeatedComments(yaml)).isSameAs(yaml);
    }
}
