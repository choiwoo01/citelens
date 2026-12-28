/*
 * @citelens-id: CL-LNS-APP-003
 * @citelens-feature: lens
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러
 * @citelens-reqs: FR-401, FR-402, NFR-04, NFR-05, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-APP-003.md
 * @citelens-depends-on: CL-LNS-DOM-001, CL-LNS-DOM-002, CL-LNS-DOM-004, CL-LNS-DOM-006, CL-LNS-DOM-007, CL-LNS-DOM-008, CL-LNS-DOM-009, CL-LNS-PIN-003, CL-LNS-POU-001, CL-LNS-POU-002, CL-LNS-POU-003, CL-LNS-POU-004, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.lens.application.service;

import com.citelens.lens.application.port.in.RunFullTextLensUseCase;
import com.citelens.lens.application.port.out.FullTextSourcePort;
import com.citelens.lens.application.port.out.LensLlmPort;
import com.citelens.lens.application.port.out.LensPaperSourcePort;
import com.citelens.lens.application.port.out.PaperLensRepositoryPort;
import com.citelens.lens.domain.EvidenceVerifier;
import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.IndexedDocument;
import com.citelens.lens.domain.LensAxisType;
import com.citelens.lens.domain.OaLicensePolicy;
import com.citelens.lens.domain.PaperLens;
import com.citelens.lens.domain.VerificationStatus;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.net.URI;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RunFullTextLensHandler implements RunFullTextLensUseCase {
    private static final Logger log = LoggerFactory.getLogger(RunFullTextLensHandler.class);
    private static final Pattern PMCID_PATTERN = Pattern.compile("^PMC[0-9]+$");

    private final LensPaperSourcePort paperSourcePort;
    private final PaperLensRepositoryPort repositoryPort;
    private final LensLlmPort lensLlmPort;
    private final List<FullTextSourcePort> fullTextSources;
    private final OaLicensePolicy oaLicensePolicy;
    private final EvidenceVerifier evidenceVerifier;

    public RunFullTextLensHandler(
            LensPaperSourcePort paperSourcePort,
            PaperLensRepositoryPort repositoryPort,
            LensLlmPort lensLlmPort,
            List<FullTextSourcePort> fullTextSources,
            OaLicensePolicy oaLicensePolicy,
            EvidenceVerifier evidenceVerifier
    ) {
        this.paperSourcePort = paperSourcePort;
        this.repositoryPort = repositoryPort;
        this.lensLlmPort = lensLlmPort;
        this.fullTextSources = fullTextSources;
        this.oaLicensePolicy = oaLicensePolicy;
        this.evidenceVerifier = evidenceVerifier;
    }

    @Override
    public ExecutionOutcome run(Command command) {
        FullTextCandidate candidate = paperSourcePort.findFullTextCandidate(command.paperId())
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PAPER_NOT_FOUND, "Paper not found for paperId=" + command.paperId().value()
                ));
        if (!candidate.reviewStatus().isAllowedForLensExtraction()) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "Lens analysis blocked for reviewStatus=" + candidate.reviewStatus().name()
            );
        }

        IndexedDocument doc = resolveDocument(candidate);
        String oaSourceUrl = resolveOaSourceUrl(candidate);
        // Intentionally outside @Transactional so DB connections are never held during parser/LLM I/O.
        PaperLens raw = lensLlmPort.extractDocumentLens(doc, command.schemaVersion(), command.promptVersion());
        PaperLens verified = verifyWithSingleAxisRetry(raw, doc, oaSourceUrl, command.schemaVersion(), command.promptVersion());
        repositoryPort.saveLens(verified);
        boolean partial = !verified.omittedAxes().isEmpty() || "ABSTRACT_ONLY".equals(verified.sourceMode());
        return new ExecutionOutcome(verified, partial);
    }

    private String resolveOaSourceUrl(FullTextCandidate candidate) {
        if (!candidate.isOpenAccess()) {
            return null;
        }
        String safePdf = sanitizeHttpUrl(candidate.oaPdfUrl());
        if (safePdf != null) {
            return safePdf;
        }
        if (candidate.pmcid() != null) {
            String pmcid = candidate.pmcid().trim();
            if (PMCID_PATTERN.matcher(pmcid).matches()) {
                return "https://pmc.ncbi.nlm.nih.gov/articles/" + pmcid + "/";
            }
        }
        return null;
    }

    private String sanitizeHttpUrl(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c <= 0x20 || c == 0x7F) {
                return null;
            }
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }
            if (uri.getHost() == null || uri.getHost().isBlank() || uri.getUserInfo() != null) {
                return null;
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private IndexedDocument resolveDocument(FullTextCandidate candidate) {
        if (oaLicensePolicy.isFullTextAllowed(candidate.isOpenAccess(), candidate.oaLicense())) {
            for (FullTextSourcePort source : fullTextSources) {
                if (!source.supports(candidate)) {
                    continue;
                }
                Optional<IndexedDocument> doc = source.fetchIndexedFullText(candidate);
                if (doc.isPresent() && !doc.get().sentences().isEmpty()) {
                    return doc.get();
                }
            }
        }
        if (candidate.abstractText() == null || candidate.abstractText().isBlank()) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "No OA full-text or abstract available for paperId=" + candidate.paperId().value()
            );
        }
        return IndexedDocument.fromAbstract(candidate.paperId(), candidate.title(), candidate.abstractText());
    }

    private PaperLens verifyWithSingleAxisRetry(
            PaperLens raw, IndexedDocument doc, String oaSourceUrl, int schemaVersion, String promptVersion
    ) {
        Map<LensAxisType, PaperLens.AxisContent> finalAxes = new EnumMap<>(LensAxisType.class);
        List<String> omitted = new ArrayList<>();
        for (LensAxisType axis : LensAxisType.values()) {
            var first = evidenceVerifier.verifyAxis(axis, raw.axes().get(axis), doc, oaSourceUrl);
            if (first.status() instanceof VerificationStatus.Verified) {
                finalAxes.put(axis, first.content());
                continue;
            }
            String reason = ((VerificationStatus.OmittedUnverified) first.status()).reason();
            var retryResult = retryOnceSafely(doc, axis, reason, oaSourceUrl, schemaVersion, promptVersion);
            if (retryResult.isPresent()) {
                finalAxes.put(axis, retryResult.get().content());
                if (retryResult.get().status() instanceof VerificationStatus.OmittedUnverified) {
                    omitted.add(axis.name());
                }
            } else {
                finalAxes.put(axis, first.content());
                omitted.add(axis.name());
            }
        }
        return new PaperLens(
                raw.paperId(), raw.sourceMode(), raw.schemaVersion(), raw.promptVersion(),
                raw.modelName(), finalAxes, omitted, raw.promptTokens(), raw.completionTokens(), raw.createdAt()
        );
    }

    private Optional<EvidenceVerifier.AxisVerificationResult> retryOnceSafely(
            IndexedDocument doc, LensAxisType axis, String reason, String oaSourceUrl, int schemaVersion, String promptVersion
    ) {
        try {
            PaperLens.AxisContent retried = lensLlmPort.retryAxis(doc, axis, reason, schemaVersion, promptVersion);
            return Optional.of(evidenceVerifier.verifyAxis(axis, retried, doc, oaSourceUrl));
        } catch (RuntimeException ex) {
            log.warn("Single-axis retry failed for paper={} axis={}: {}",
                    doc.paperId().value(), axis.name(), ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
