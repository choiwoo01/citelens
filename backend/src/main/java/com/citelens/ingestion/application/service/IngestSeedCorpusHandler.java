/*
 * @citelens-id: CL-ING-APP-001
 * @citelens-feature: ingestion
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: Snowball 역방향 확장(Batch Coalescing) 시드 적재 유스케이스 핸들러
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-APP-001.md
 * @citelens-depends-on: CL-ING-DOM-001, CL-ING-PIN-001, CL-ING-POU-001, CL-ING-POU-002, CL-PPR-DOM-003, CL-PPR-DOM-011
 */
package com.citelens.ingestion.application.service;

import com.citelens.ingestion.application.port.in.IngestSeedCorpusUseCase;
import com.citelens.ingestion.application.port.out.AcademicBatchSourcePort;
import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.ingestion.domain.IngestionSummary;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class IngestSeedCorpusHandler implements IngestSeedCorpusUseCase {
    private static final int BATCH_SIZE = 50;
    private final AcademicBatchSourcePort sourcePort;
    private final BulkPaperUpsertPort upsertPort;

    public IngestSeedCorpusHandler(AcademicBatchSourcePort sourcePort, BulkPaperUpsertPort upsertPort) {
        this.sourcePort = sourcePort;
        this.upsertPort = upsertPort;
    }

    @Override
    public IngestionSummary execute(Command command) {
        long start = System.currentTimeMillis();
        Set<String> seenOpenAlex = new LinkedHashSet<>();
        List<NormalizedPaperDraft> collected = new ArrayList<>();
        List<NormalizedPaperDraft> currentFrontier = fetchSeeds(command.seedArxivIds());

        recordBatch(currentFrontier, seenOpenAlex, collected);
        for (int hop = 1; hop <= command.maxHops(); hop++) {
            List<String> nextIds = collectUnseenReferences(currentFrontier, seenOpenAlex, command.maxRefsPerPaper());
            if (nextIds.isEmpty()) {
                break;
            }
            List<NormalizedPaperDraft> nextFrontier = fetchByOpenAlexChunks(nextIds);
            recordBatch(nextFrontier, seenOpenAlex, collected);
            currentFrontier = nextFrontier;
        }

        BulkPaperUpsertPort.UpsertResult result = upsertPort.upsertBatch(collected);
        long elapsed = System.currentTimeMillis() - start;
        return new IngestionSummary(collected.size(), result.papersUpserted(), result.edgesUpserted(), elapsed);
    }

    private List<NormalizedPaperDraft> fetchSeeds(List<String> arxivIds) {
        List<NormalizedPaperDraft> out = new ArrayList<>();
        for (int i = 0; i < arxivIds.size(); i += BATCH_SIZE) {
            List<String> chunk = arxivIds.subList(i, Math.min(i + BATCH_SIZE, arxivIds.size()));
            out.addAll(sourcePort.fetchByArxivIds(chunk));
        }
        return out;
    }

    private List<NormalizedPaperDraft> fetchByOpenAlexChunks(List<String> ids) {
        List<NormalizedPaperDraft> out = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += BATCH_SIZE) {
            List<String> chunk = ids.subList(i, Math.min(i + BATCH_SIZE, ids.size()));
            out.addAll(sourcePort.fetchByOpenAlexIds(chunk));
        }
        return out;
    }

    private void recordBatch(
            List<NormalizedPaperDraft> batch,
            Set<String> seenOpenAlex,
            List<NormalizedPaperDraft> collected
    ) {
        for (NormalizedPaperDraft draft : batch) {
            String oaId = draft.externalIds().get(ExternalIdType.OPENALEX);
            if (oaId != null) {
                seenOpenAlex.add(oaId);
            }
            collected.add(draft);
        }
    }

    private List<String> collectUnseenReferences(
            List<NormalizedPaperDraft> frontier,
            Set<String> seenOpenAlex,
            int maxRefsPerPaper
    ) {
        Set<String> refs = new LinkedHashSet<>();
        for (NormalizedPaperDraft draft : frontier) {
            int added = 0;
            for (String refId : draft.referencedOpenAlexIds()) {
                if (added >= maxRefsPerPaper) {
                    break;
                }
                if (seenOpenAlex.add(refId)) {
                    refs.add(refId);
                    added++;
                }
            }
        }
        return new ArrayList<>(refs);
    }
}
