/*
 * @citelens-id: CL-LNS-AIN-006
 * @citelens-feature: lens
 * @citelens-layer: adapter-in
 * @citelens-pattern: ResponseDto
 * @citelens-role: 논문 저자 목록 및 저자 관점 진화 궤적 OpenAPI 1:1 매핑 응답 DTO
 * @citelens-reqs: FR-404
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AIN-006.md
 * @citelens-depends-on: CL-LNS-DOM-011
 */
package com.citelens.lens.adapter.in.web;

import com.citelens.lens.domain.AuthorTrajectory;
import java.time.Instant;
import java.util.List;

public final class AuthorTrajectoryResponseDto {
    private AuthorTrajectoryResponseDto() {}

    public static PaperAuthorsResponse fromAuthors(long paperId, List<AuthorTrajectory.PaperAuthorItem> items) {
        return new PaperAuthorsResponse(
                paperId,
                items.stream().map(a -> new PaperAuthorDto(
                        a.openAlexAuthorId(), a.displayName(), a.orcid(), a.authorPosition(),
                        a.corresponding(), a.peerReviewedPaperCount(), a.analyzedPaperCount()
                )).toList()
        );
    }

    public static TrajectoryResponse fromTrajectory(AuthorTrajectory.TrajectoryView view) {
        var a = view.author();
        return new TrajectoryResponse(
                new AuthorProfileDto(
                        a.openAlexAuthorId(), a.displayName(), a.orcid(),
                        a.peerReviewedPaperCount(), a.analyzedPaperCount()
                ),
                view.promptVersion(), view.schemaVersion(), view.sourceFingerprint(),
                view.stale(), view.modelName(), view.overallEvolution(),
                view.papers().stream().map(p -> new RepresentativePaperDto(
                        p.paperId(), p.title(), p.publishedYear(), p.venueRaw(),
                        p.citationCount(), p.sourceMode(), p.lensCreatedAt()
                )).toList(),
                view.shifts().stream().map(s -> new ShiftDto(
                        s.fromPaperId(), s.toPaperId(), s.axis(), s.shiftSummary(),
                        s.verificationStatus(),
                        s.evidenceRefs().stream().map(r -> new EvidenceRefDto(
                                r.paperId(), r.sentenceId(), r.verbatimQuote(), r.verified()
                        )).toList()
                )).toList(),
                view.omittedShiftCount(), view.promptTokens(), view.completionTokens(), view.createdAt()
        );
    }

    public record PaperAuthorDto(
            String openAlexAuthorId, String displayName, String orcid, int authorPosition,
            boolean corresponding, int peerReviewedPaperCount, int analyzedPaperCount
    ) {}

    public record PaperAuthorsResponse(long paperId, List<PaperAuthorDto> authors) {}

    public record AuthorProfileDto(
            String openAlexAuthorId, String displayName, String orcid,
            int peerReviewedPaperCount, int analyzedPaperCount
    ) {}

    public record RepresentativePaperDto(
            long paperId, String title, Integer publishedYear, String venueRaw,
            int citationCount, String sourceMode, Instant lensCreatedAt
    ) {}

    public record EvidenceRefDto(long paperId, String sentenceId, String verbatimQuote, boolean verified) {}

    public record ShiftDto(
            long fromPaperId, long toPaperId, String axis, String shiftSummary,
            String verificationStatus, List<EvidenceRefDto> evidenceRefs
    ) {}

    public record TrajectoryResponse(
            AuthorProfileDto author, String promptVersion, int schemaVersion,
            String sourceFingerprint, boolean stale, String modelName, String overallEvolution,
            List<RepresentativePaperDto> papers, List<ShiftDto> shifts, int omittedShiftCount,
            int promptTokens, int completionTokens, Instant createdAt
    ) {}
}
