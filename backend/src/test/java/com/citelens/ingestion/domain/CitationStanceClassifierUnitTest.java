package com.citelens.ingestion.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.citelens.dependencytree.domain.CitationContextSnippet;
import com.citelens.dependencytree.domain.CitationStance;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CitationStanceClassifierUnitTest {

    private final CitationStanceClassifier classifier = new CitationStanceClassifier();

    @Test
    void classifiesContrastingSupportingMentioningAndAvoidsSubstringFalsePositives() {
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

        // False-positive traps that must NOT trigger CONTRASTING or SUPPORTING
        for (String neutral : List.of(
                "The proposed treatment was non-inferior to standard care.",
                "We describe the setup in the following section.",
                "This claim remains unsupported and unconfirmed in our setting.",
                "The benchmark revealed no limitations under extensive load."
        )) {
            assertThat(classifier.classify(List.of("background"), List.of(neutral)).stance())
                    .as("Expected MENTIONING for: %s", neutral)
                    .isEqualTo(CitationStance.MENTIONING);
        }

        var empty = classifier.classify(Arrays.asList(null, " "), Arrays.asList(null, "\u0000\u0007   "));
        assertThat(empty.stance()).isEqualTo(CitationStance.UNCLASSIFIED);
        assertThat(empty.boundedContexts()).isEmpty();
    }

    @Test
    void enforcesSerializedJsonbCapAndStripsControlCharsAndSurrogateSplits() {
        List<String> heavyEscaped = CitationContextSnippet.truncateSnippets(List.of(
                "\u0000\u0001" + "\\\"".repeat(400),
                "\"".repeat(600),
                "C".repeat(200)
        ));
        assertThat(heavyEscaped).hasSize(2);
        assertThat(heavyEscaped.get(0)).doesNotContain("\u0000", "\u0001");
        assertThat(CitationContextSnippet.estimateJsonbTextLength(heavyEscaped))
                .isLessThanOrEqualTo(CitationContextSnippet.MAX_SERIALIZED_JSON_CHARS);

        String emojiHeavy = "a".repeat(499) + "\uD83D\uDE00" + "b";
        List<String> emojiOut = CitationContextSnippet.truncateSnippets(List.of(emojiHeavy));
        String first = emojiOut.get(0);
        assertThat(Character.isHighSurrogate(first.charAt(first.length() - 1))).isFalse();
    }
}
