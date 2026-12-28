/*
 * @citelens-id: CL-ING-APP-003
 * @citelens-feature: ingestion
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러
 * @citelens-reqs: FR-103, NFR-01, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-APP-003.md
 * @citelens-depends-on: CL-ING-DOM-005, CL-ING-DOM-006, CL-ING-PIN-003, CL-ING-POU-001, CL-ING-POU-002, CL-ING-POU-003, CL-ING-POU-008, CL-ING-POU-009, CL-PPR-DOM-003, CL-PPR-DOM-011, CL-PPR-DOM-014, CL-PPR-PIN-004, CL-SHR-DOM-001, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.application.service;

import com.citelens.ingestion.application.port.in.ImportPaperByIdentifierUseCase;
import com.citelens.ingestion.application.port.out.AcademicBatchSourcePort;
import com.citelens.ingestion.application.port.out.ArxivFallbackSourcePort;
import com.citelens.ingestion.application.port.out.BulkPaperUpsertPort;
import com.citelens.ingestion.application.port.out.PaperEnrichmentPort;
import com.citelens.ingestion.application.port.out.PaperImportLookupPort;
import com.citelens.ingestion.domain.ImportedPaperSummary;
import com.citelens.ingestion.domain.PaperImportIdentifier;
import com.citelens.paper.application.port.in.EmbedSinglePaperUseCase;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.PaperId;
import com.citelens.shared.domain.SsrfUrlPolicy;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ImportPaperByIdentifierHandler implements ImportPaperByIdentifierUseCase {
    private static final Logger log = LoggerFactory.getLogger(ImportPaperByIdentifierHandler.class);

    private final PaperImportLookupPort lookupPort;
    private final AcademicBatchSourcePort sourcePort;
    private final ArxivFallbackSourcePort arxivFallbackSourcePort;
    private final List<PaperEnrichmentPort> enrichers;
    private final BulkPaperUpsertPort upsertPort;
    private final EmbedSinglePaperUseCase embedSinglePaperUseCase;
    private final SsrfUrlPolicy.DnsResolver dnsResolver;

    public ImportPaperByIdentifierHandler(
            PaperImportLookupPort lookupPort,
            AcademicBatchSourcePort sourcePort,
            ArxivFallbackSourcePort arxivFallbackSourcePort,
            List<PaperEnrichmentPort> enrichers,
            BulkPaperUpsertPort upsertPort,
            EmbedSinglePaperUseCase embedSinglePaperUseCase,
            SsrfUrlPolicy.DnsResolver dnsResolver
    ) {
        this.lookupPort = lookupPort;
        this.sourcePort = sourcePort;
        this.arxivFallbackSourcePort = arxivFallbackSourcePort;
        this.enrichers = List.copyOf(enrichers);
        this.upsertPort = upsertPort;
        this.embedSinglePaperUseCase = embedSinglePaperUseCase;
        this.dnsResolver = dnsResolver;
    }

    @Override
    public ImportedPaperSummary execute(Command command) {
        if (command == null) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Import command must not be null");
        }
        PaperImportIdentifier parsed = PaperImportIdentifier.parse(command.identifier(), dnsResolver);
        ExternalIdType idType = toExternalIdType(parsed.kind());

        Optional<ImportedPaperSummary> existing = lookupPort.findExistingByExternalId(idType, parsed.normalizedId());
        if (existing.isPresent()) {
            ImportedPaperSummary found = existing.get();
            boolean embedded = found.embeddingGenerated();
            if (command.generateEmbedding() && !embedded) {
                embedded = embedSinglePaperUseCase.embedIfMissing(new PaperId(found.paperId()));
            }
            return found.withCreatedAndEmbedding(false, embedded);
        }

        // Intentionally outside @Transactional so external academic HTTP calls never hold a DB connection.
        NormalizedPaperDraft draft = fetchSingleDraft(parsed)
                .filter(d -> matchesIdentifier(d, idType, parsed.normalizedId()))
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND,
                        "Paper could not be found in external academic sources for " + parsed.normalizedId()
                ));
        NormalizedPaperDraft enriched = applyEnrichers(draft);
        if (enriched.integrity().reviewStatus() == ReviewStatus.EXCLUDED_NOISE) {
            throw new DomainException(
                    ErrorCode.UNPROCESSABLE_ENTITY,
                    "Document classified as EXCLUDED_NOISE and cannot be imported"
            );
        }
        BulkPaperUpsertPort.UpsertResult upsertResult = upsertPort.upsertBatch(List.of(enriched));
        boolean created = upsertResult.insertedCount() > 0;
        long paperId = lookupPort.findPaperIdByExternalIds(enriched.externalIds())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.INTERNAL_ERROR, "Imported paper could not be resolved after upsert"
                ));
        boolean embedded = false;
        if (command.generateEmbedding()) {
            embedded = embedSinglePaperUseCase.embedIfMissing(new PaperId(paperId));
        }
        ImportedPaperSummary summary = lookupPort.findSummaryByPaperId(paperId)
                .orElseThrow(() -> new DomainException(ErrorCode.INTERNAL_ERROR, "Imported paper summary missing"));
        return summary.withIdentifier(parsed.kind().name(), parsed.normalizedId())
                .withCreatedAndEmbedding(created, command.generateEmbedding() ? (embedded || summary.embeddingGenerated()) : summary.embeddingGenerated());
    }

    private Optional<NormalizedPaperDraft> fetchSingleDraft(PaperImportIdentifier parsed) {
        Optional<NormalizedPaperDraft> primary = switch (parsed.kind()) {
            case DOI -> sourcePort.fetchSingleByDoiIncludingNoise(parsed.normalizedId());
            case OPENALEX -> sourcePort.fetchSingleByOpenAlexIncludingNoise(parsed.normalizedId());
            case ARXIV -> sourcePort.fetchSingleByArxivIncludingNoise(parsed.normalizedId());
        };
        if (primary.isPresent()) {
            return primary;
        }
        if (parsed.kind() != PaperImportIdentifier.Kind.ARXIV) {
            return Optional.empty();
        }
        try {
            return arxivFallbackSourcePort.fetchDraftByArxivId(parsed.normalizedId());
        } catch (RuntimeException ex) {
            log.warn("arXiv Atom fallback failed for {}: {}", parsed.normalizedId(), ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private boolean matchesIdentifier(NormalizedPaperDraft draft, ExternalIdType type, String normalizedId) {
        String actual = draft.externalIds().get(type);
        return actual != null && actual.equalsIgnoreCase(normalizedId);
    }

    private NormalizedPaperDraft applyEnrichers(NormalizedPaperDraft draft) {
        NormalizedPaperDraft current = draft;
        for (PaperEnrichmentPort enricher : enrichers) {
            if (!enricher.supports(current.integrity().domainProfile())) {
                continue;
            }
            List<NormalizedPaperDraft> enriched = enricher.enrichBatch(List.of(current));
            if (enriched != null && !enriched.isEmpty()) {
                current = enriched.get(0);
            }
        }
        return current;
    }

    private ExternalIdType toExternalIdType(PaperImportIdentifier.Kind kind) {
        return switch (kind) {
            case DOI -> ExternalIdType.DOI;
            case ARXIV -> ExternalIdType.ARXIV;
            case OPENALEX -> ExternalIdType.OPENALEX;
        };
    }
}
