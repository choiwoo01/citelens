package com.citelens.ingestion.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.dependencytree.domain.CitationStance;
import java.util.List;
import org.junit.jupiter.api.Test;

class CitationStanceClassifierUnitTest {

    private final CitationStanceClassifier classifier = new CitationStanceClassifier();

    @Test
    void classifiesContrastingSupportingMentioningAndUnclassifiedWithM03Caps() {
        var contrasting = classifier.classify(
                List.of("background", "methodology"),
                List.of("We adopt their backbone, however our method outperforms it with lower memory.")
        );
        assertThat(contrasting.stance()).isEqualTo(CitationStance.CONTRASTING);
        assertThat(contrasting.intentType()).isEqualTo("METHODOLOGY");

        var supporting = classifier.classify(
                List.of("result"),
                List.of("Our benchmark numbers are consistent with prior scaling results.")
        );
        assertThat(supporting.stance()).isEqualTo(CitationStance.SUPPORTING);
        assertThat(supporting.intentType()).isEqualTo("RESULT");

        var mentioning = classifier.classify(
                List.of("background"),
                List.of("Transformers were introduced for sequence transduction tasks.")
        );
        assertThat(mentioning.stance()).isEqualTo(CitationStance.MENTIONING);
        assertThat(mentioning.intentType()).isEqualTo("BACKGROUND");

        var empty = classifier.classify(List.of(), List.of());
        assertThat(empty.stance()).isEqualTo(CitationStance.UNCLASSIFIED);
        assertThat(empty.boundedContexts()).isEmpty();
    }

    @Test
    void truncatesContextsToAtMostTwoSnippetsAnd500CharsEach() {
        List<String> truncated = CitationContextSnippet.truncateSnippets(List.of(
                "A".repeat(700),
                "B".repeat(700),
                "C".repeat(200)
        ));
        assertThat(truncated).hasSize(2);
        assertThat(truncated.get(0).length()).isLessThanOrEqualTo(500);
        assertThat(truncated.get(1).length()).isLessThanOrEqualTo(500);
        assertThat(truncated.get(0).length() + truncated.get(1).length()).isLessThanOrEqualTo(1_000);
    }
}
