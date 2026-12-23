/*
 * @citelens-id: CL-PPR-CFG-001
 * @citelens-feature: paper
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CFG-001.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-005, CL-PPR-DOM-006, CL-PPR-DOM-017, CL-PPR-DOM-018
 */
package com.citelens.paper.config;

import com.citelens.paper.domain.CitationAccelerationCalculator;
import com.citelens.paper.domain.PeerReviewStatusClassifier;
import com.citelens.paper.domain.ReciprocalRankFusion;
import com.citelens.paper.domain.VenueClassifier;
import com.citelens.paper.domain.VenueTier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

@Configuration
public class PaperDomainConfig {

    @Bean
    public VenueClassifier venueClassifier(ObjectMapper objectMapper) throws IOException {
        ClassPathResource resource = new ClassPathResource("data/venue-dictionary.json");
        Map<String, VenueTier> aliasMap = new HashMap<>();
        Map<String, String> coreRankMap = new HashMap<>();
        List<String> preprintKeywords = new ArrayList<>();
        List<String> workshopKeywords = new ArrayList<>();
        try (InputStream is = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(is);
            JsonNode tiers = root.path("tiers");
            loadTier(tiers.path("TOP_CONF"), VenueTier.TOP_CONF, aliasMap, coreRankMap);
            loadTier(tiers.path("TOP_JOURNAL"), VenueTier.TOP_JOURNAL, aliasMap, coreRankMap);
            for (JsonNode kw : root.path("fallbackRules").path("preprintKeywords")) {
                preprintKeywords.add(kw.asText().toLowerCase(Locale.ROOT));
            }
            for (JsonNode kw : root.path("fallbackRules").path("workshopKeywords")) {
                workshopKeywords.add(kw.asText().toLowerCase(Locale.ROOT));
            }
        }
        return new VenueClassifier(aliasMap, preprintKeywords, coreRankMap, workshopKeywords);
    }

    @Bean
    public CitationAccelerationCalculator citationAccelerationCalculator() {
        return new CitationAccelerationCalculator();
    }

    @Bean
    public PeerReviewStatusClassifier peerReviewStatusClassifier() {
        return new PeerReviewStatusClassifier();
    }

    @Bean
    public ReciprocalRankFusion reciprocalRankFusion() {
        return new ReciprocalRankFusion();
    }

    private void loadTier(
            JsonNode arrayNode, VenueTier tier, Map<String, VenueTier> aliasMap, Map<String, String> coreRankMap
    ) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode entry : arrayNode) {
            String coreRank = entry.path("coreRank").asText("").trim();
            String canonical = entry.path("canonical").asText("").trim().toLowerCase(Locale.ROOT);
            if (!canonical.isEmpty()) {
                aliasMap.put(canonical, tier);
                if (!coreRank.isEmpty()) {
                    coreRankMap.put(canonical, coreRank);
                }
            }
            for (JsonNode alias : entry.path("aliases")) {
                String norm = alias.asText("").trim().toLowerCase(Locale.ROOT);
                if (!norm.isEmpty()) {
                    aliasMap.put(norm, tier);
                    if (!coreRank.isEmpty()) {
                        coreRankMap.put(norm, coreRank);
                    }
                }
            }
        }
    }
}
