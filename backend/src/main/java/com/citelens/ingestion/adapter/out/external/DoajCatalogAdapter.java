/*
 * @citelens-id: CL-ING-AOU-007
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: LocalCatalogEnricher
 * @citelens-role: DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터
 * @citelens-reqs: FR-102, NFR-03, NFR-04
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-007.md
 * @citelens-depends-on: CL-ING-POU-003, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-PPR-DOM-015, CL-PPR-DOM-016, CL-PPR-DOM-017
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.PaperEnrichmentPort;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.PeerReviewStatusClassifier;
import com.citelens.paper.domain.TrustSignals;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class DoajCatalogAdapter implements PaperEnrichmentPort {
    private final Set<String> verifiedJournalTitles;
    private final PeerReviewStatusClassifier classifier;

    public DoajCatalogAdapter(PeerReviewStatusClassifier classifier) throws IOException {
        this.classifier = classifier;
        this.verifiedJournalTitles = loadJournalTitles();
    }

    @Override
    public String adapterName() {
        return "doaj-local-csv";
    }

    @Override
    public boolean supports(DomainProfile profile) {
        return true;
    }

    @Override
    public List<NormalizedPaperDraft> enrichBatch(List<NormalizedPaperDraft> drafts) {
        return drafts.stream().map(this::enrichOne).toList();
    }

    private NormalizedPaperDraft enrichOne(NormalizedPaperDraft draft) {
        String venue = draft.venueRaw();
        if (venue == null || venue.isBlank()) {
            return draft;
        }
        if (!verifiedJournalTitles.contains(venue.trim().toLowerCase(Locale.ROOT))) {
            return draft;
        }
        PaperIntegrityMetadata meta = draft.integrity();
        TrustSignals signals = meta.trustSignals().withDoajVerified(true);
        PeerReviewStatusClassifier.Classification cls = classifier.classify(draft.venueTier(), signals);
        return draft.withIntegrity(meta.withClassification(
                cls.reviewStatus(), cls.documentType(), signals, meta.retractionReason(), meta.retractionNoticeDoi()
        ));
    }

    private Set<String> loadJournalTitles() throws IOException {
        Set<String> titles = new HashSet<>();
        ClassPathResource res = new ClassPathResource("data/doaj-journals-sample.csv");
        try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
            br.readLine();
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] cols = line.split(",", -1);
                if (cols.length >= 1 && !cols[0].isBlank()) {
                    titles.add(cols[0].trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return Set.copyOf(titles);
    }
}
