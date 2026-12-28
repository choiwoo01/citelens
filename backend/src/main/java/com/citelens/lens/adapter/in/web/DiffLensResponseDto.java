/*
 * @citelens-id: CL-LNS-AIN-004
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDto
 * @citelens-role: Diff Lens 비교 매트릭스·종합 응답 OpenAPI 1:1 매핑 DTO 및 명시적 Mapper
 * @citelens-reqs: FR-403
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-004.md
 * @citelens-depends-on: CL-LNS-DOM-004, CL-LNS-DOM-010
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.lens.domain.DiffLensComparison;
import com.citelens.lens.domain.PaperLens;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DiffLensResponseDto(
        String comparisonHash,
        List<PaperDescriptorDto> papers,
        List<MatrixRowDto> matrix,
        List<Long> missingLensPaperIds,
        List<Long> skippedEnqueuePaperIds,
        List<EnqueuedJobDto> enqueuedJobs,
        SynthesisDto synthesis
) {
    public static DiffLensResponseDto from(DiffLensComparison.DiffLensResult result) {
        return new DiffLensResponseDto(
                result.comparisonHash(),
                result.papers().stream().map(p -> new PaperDescriptorDto(
                        p.paperId().value(), p.title(), p.publishedYear(), p.venueRaw(),
                        p.reviewStatus().name(), p.lensAvailable(), p.sourceMode(), p.lensCreatedAt()
                )).toList(),
                result.matrix().stream().map(r -> new MatrixRowDto(
                        r.axis().name(),
                        r.cells().stream().map(c -> new MatrixCellDto(
                                c.paperId(), c.available(), c.sourceMode(), c.status(),
                                c.headline(), c.detail(),
                                c.evidence().stream().map(DiffLensResponseDto::mapEvidence).toList()
                        )).toList()
                )).toList(),
                result.missingLensPaperIds(),
                result.skippedEnqueuePaperIds(),
                result.enqueuedJobs().stream().map(j -> new EnqueuedJobDto(
                        j.paperId(), j.jobId(), j.status(), j.alreadyCompleted()
                )).toList(),
                result.synthesis() != null ? mapSynthesis(result.synthesis()) : null
        );
    }

    private static EvidenceDto mapEvidence(PaperLens.Evidence e) {
        return new EvidenceDto(
                e.sectionTitle(), e.sentenceId(), e.verbatimQuote(), e.matchScore(),
                e.contextBefore(), e.contextAfter(), e.oaSourceUrl()
        );
    }

    private static SynthesisDto mapSynthesis(DiffLensComparison.DiffSynthesis s) {
        return new SynthesisDto(
                s.comparisonHash(), s.promptVersion(), s.schemaVersion(), s.modelName(),
                s.executiveSummary(),
                s.consensus().stream().map(DiffLensResponseDto::mapItem).toList(),
                s.conflicts().stream().map(DiffLensResponseDto::mapItem).toList(),
                s.researchGaps().stream().map(DiffLensResponseDto::mapItem).toList(),
                s.cacheHit(), s.promptTokens(), s.completionTokens(), s.createdAt()
        );
    }

    private static SynthesisItemDto mapItem(DiffLensComparison.SynthesisItem item) {
        return new SynthesisItemDto(item.axis(), item.summary(), item.citedPaperIds());
    }

    public record PaperDescriptorDto(
            long paperId, String title, Integer publishedYear, String venueRaw,
            String reviewStatus, boolean lensAvailable, String sourceMode, Instant lensCreatedAt
    ) {}

    public record EvidenceDto(
            String sectionTitle, String sentenceId, String verbatimQuote, double matchScore,
            String contextBefore, String contextAfter, String oaSourceUrl
    ) {}

    public record MatrixCellDto(
            long paperId, boolean available, String sourceMode, String status,
            String headline, String detail, List<EvidenceDto> evidence
    ) {}

    public record MatrixRowDto(String axis, List<MatrixCellDto> cells) {}

    public record EnqueuedJobDto(long paperId, UUID jobId, String status, boolean alreadyCompleted) {}

    public record SynthesisItemDto(String axis, String summary, List<Long> citedPaperIds) {}

    public record SynthesisDto(
            String comparisonHash, String promptVersion, int schemaVersion, String modelName,
            String executiveSummary, List<SynthesisItemDto> consensus, List<SynthesisItemDto> conflicts,
            List<SynthesisItemDto> researchGaps, boolean cacheHit, int promptTokens,
            int completionTokens, Instant createdAt
    ) {}
}
