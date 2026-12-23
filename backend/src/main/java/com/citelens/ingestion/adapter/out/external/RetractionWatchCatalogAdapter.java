/*
 * @citelens-id: CL-ING-AOU-006
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: LocalCatalogEnricher
 * @citelens-role: Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터
 * @citelens-reqs: FR-102, NFR-03, NFR-04
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-006.md
 * @citelens-depends-on: CL-ING-POU-003, CL-PPR-DOM-003, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-PPR-DOM-015, CL-PPR-DOM-016, CL-PPR-DOM-017
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.ingestion.application.port.out.PaperEnrichmentPort;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.PeerReviewStatusClassifier;
import com.citelens.paper.domain.TrustSignals;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class RetractionWatchCatalogAdapter implements PaperEnrichmentPort {
    private final Map<String, WatchEntry> byOriginalDoi;
    private final PeerReviewStatusClassifier classifier;

    public RetractionWatchCatalogAdapter(PeerReviewStatusClassifier classifier) throws IOException {
        this.classifier = classifier;
        this.byOriginalDoi = loadCatalog();
    }

    @Override
    public String adapterName() {
        return "retraction-watch-local-csv";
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
        String doi = draft.externalIds().get(ExternalIdType.DOI);
        if (doi == null) {
            return draft;
        }
        WatchEntry hit = byOriginalDoi.get(doi.trim().toLowerCase(Locale.ROOT));
        if (hit == null) {
            return draft;
        }
        PaperIntegrityMetadata meta = draft.integrity();
        TrustSignals updatedSignals = meta.trustSignals().withRetractionWatch(hit.nature());
        PeerReviewStatusClassifier.Classification cls = classifier.classify(draft.venueTier(), updatedSignals);
        return draft.withIntegrity(meta.withClassification(
                cls.reviewStatus(), cls.documentType(), updatedSignals, hit.reason(), hit.noticeDoi()
        ));
    }

    private Map<String, WatchEntry> loadCatalog() throws IOException {
        Map<String, WatchEntry> map = new HashMap<>();
        ClassPathResource res = new ClassPathResource("data/retraction-watch-sample.csv");
        try (BufferedReader br = new BufferedReader(new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8))) {
            String header = br.readLine();
            if (header == null) {
                return map;
            }
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] cols = line.split(",", -1);
                if (cols.length >= 18) {
                    String noticeDoi = cols[11].trim().toLowerCase(Locale.ROOT);
                    String originalDoi = cols[14].trim().toLowerCase(Locale.ROOT);
                    String nature = cols[16].trim();
                    String reason = cols[17].trim();
                    if (!originalDoi.isEmpty()) {
                        map.put(originalDoi, new WatchEntry(nature, reason, noticeDoi));
                    }
                }
            }
        }
        return Map.copyOf(map);
    }

    private record WatchEntry(String nature, String reason, String noticeDoi) {}
}
