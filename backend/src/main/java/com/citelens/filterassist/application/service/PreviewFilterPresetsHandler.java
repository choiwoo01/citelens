/*
 * @citelens-id: CL-FLT-APP-001
 * @citelens-feature: filterassist
 * @citelens-layer: application
 * @citelens-pattern: UseCaseHandler
 * @citelens-role: 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러
 * @citelens-reqs: FR-201, FR-202, FR-203, NFR-01, NFR-04, NFR-05
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-APP-001.md
 * @citelens-depends-on: CL-FLT-DOM-003, CL-FLT-DOM-005, CL-FLT-DOM-006, CL-FLT-DOM-007, CL-FLT-DOM-008, CL-FLT-PIN-001, CL-FLT-POU-001, CL-FLT-POU-002, CL-FLT-POU-003, CL-PPR-DOM-012, CL-SHR-CFG-003, CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.filterassist.application.service;

import com.citelens.filterassist.application.port.in.PreviewFilterPresetsUseCase;
import com.citelens.filterassist.application.port.out.FilterAssistCachePort;
import com.citelens.filterassist.application.port.out.FilterDryRunPort;
import com.citelens.filterassist.application.port.out.FilterPresetLlmPort;
import com.citelens.filterassist.domain.AutoRelaxationEngine;
import com.citelens.filterassist.domain.FilterAssistPreview;
import com.citelens.filterassist.domain.FilterPresetAst;
import com.citelens.filterassist.domain.NormalizedFilterHash;
import com.citelens.filterassist.domain.RuleBasedPresetFallback;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PreviewFilterPresetsHandler implements PreviewFilterPresetsUseCase {
    private static final Logger log = LoggerFactory.getLogger(PreviewFilterPresetsHandler.class);
    private static final int MIN_QUESTION_LEN = 2;
    private static final int MAX_QUESTION_LEN = 500;
    private static final long STAMPEDE_WAIT_MS = 40L;

    private final FilterPresetLlmPort llmPort;
    private final FilterDryRunPort dryRunPort;
    private final FilterAssistCachePort cachePort;
    private final RuleBasedPresetFallback fallbackPolicy;
    private final AutoRelaxationEngine relaxationEngine;
    private final CiteLensRuntimeProperties properties;

    public PreviewFilterPresetsHandler(
            FilterPresetLlmPort llmPort,
            FilterDryRunPort dryRunPort,
            FilterAssistCachePort cachePort,
            RuleBasedPresetFallback fallbackPolicy,
            AutoRelaxationEngine relaxationEngine,
            CiteLensRuntimeProperties properties
    ) {
        this.llmPort = llmPort;
        this.dryRunPort = dryRunPort;
        this.cachePort = cachePort;
        this.fallbackPolicy = fallbackPolicy;
        this.relaxationEngine = relaxationEngine;
        this.properties = properties;
    }

    @Override
    public FilterAssistPreview preview(Command command) {
        String question = validateQuestion(command.question());
        DomainProfile profile = command.domainProfile() == null ? DomainProfile.CS_AI : command.domainProfile();
        boolean peerReviewedOnly = command.peerReviewedOnly();
        String promptVersion = properties.prompt().filterPromptVersion();

        PresetResolution resolved = resolvePresets(question, profile, peerReviewedOnly, promptVersion);
        List<FilterAssistPreview.PresetPreview> previews = resolved.presets().stream()
                .map(ast -> relaxationEngine.evaluateWithRelaxation(
                        ast, candidate -> runCachedDryRun(candidate, profile, peerReviewedOnly)
                ))
                .toList();
        return new FilterAssistPreview(resolved.degradedMode(), promptVersion, previews);
    }

    private String validateQuestion(String raw) {
        if (raw == null) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "question must not be null");
        }
        String trimmed = raw.trim();
        if (trimmed.length() < MIN_QUESTION_LEN || trimmed.length() > MAX_QUESTION_LEN) {
            throw new DomainException(
                    ErrorCode.INVALID_REQUEST,
                    "question length must be between " + MIN_QUESTION_LEN + " and " + MAX_QUESTION_LEN
            );
        }
        return trimmed;
    }

    private PresetResolution resolvePresets(
            String question,
            DomainProfile profile,
            boolean peerReviewedOnly,
            String promptVersion
    ) {
        String qHash = NormalizedFilterHash.hashQuestion(question, profile, peerReviewedOnly, promptVersion);
        Optional<List<FilterPresetAst>> cached = cachePort.getQuestionPresets(qHash);
        if (cached.isPresent() && cached.get().size() == 3) {
            return new PresetResolution(cached.get(), false);
        }
        try {
            List<FilterPresetAst> generated = llmPort.generatePresets(question, profile, peerReviewedOnly);
            if (generated == null || generated.size() != 3) {
                throw new DomainException(ErrorCode.EXTERNAL_LLM_ERROR, "LLM must return exactly 3 presets");
            }
            cachePort.putQuestionPresets(qHash, generated);
            return new PresetResolution(generated, false);
        } catch (RuntimeException ex) {
            log.warn("Filter assist LLM fallback activated: {}", ex.getClass().getSimpleName());
            return new PresetResolution(fallbackPolicy.generate(question), true);
        }
    }

    private FilterAssistPreview.DryRunMetrics runCachedDryRun(
            FilterPresetAst candidate,
            DomainProfile profile,
            boolean peerReviewedOnly
    ) {
        String drHash = NormalizedFilterHash.hashDryRun(candidate, profile, peerReviewedOnly);
        Optional<FilterAssistPreview.DryRunMetrics> cached = cachePort.getDryRun(drHash);
        if (cached.isPresent()) {
            return cached.get().withCacheHit(true);
        }
        boolean lockAcquired = cachePort.tryAcquireDryRunLock(drHash);
        if (!lockAcquired) {
            sleepBriefly();
            Optional<FilterAssistPreview.DryRunMetrics> retry = cachePort.getDryRun(drHash);
            if (retry.isPresent()) {
                return retry.get().withCacheHit(true);
            }
        }
        try {
            FilterAssistPreview.DryRunMetrics computed = dryRunPort.executeDryRun(
                    candidate, profile, peerReviewedOnly
            ).withCacheHit(false);
            cachePort.putDryRun(drHash, computed);
            return computed;
        } finally {
            if (lockAcquired) {
                cachePort.releaseDryRunLock(drHash);
            }
        }
    }

    private void sleepBriefly() {
        try {
            Thread.sleep(STAMPEDE_WAIT_MS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private record PresetResolution(List<FilterPresetAst> presets, boolean degradedMode) {}
}
