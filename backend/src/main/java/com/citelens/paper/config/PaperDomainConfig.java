/*
 * @citelens-id: CL-PPR-CFG-001
 * @citelens-feature: paper
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-CFG-001.md
 * @citelens-depends-on: CL-PPR-DOM-004, CL-PPR-DOM-005, CL-PPR-DOM-006
 */
package com.citelens.paper.config;

import com.citelens.paper.domain.CitationAccelerationCalculator;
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
        List<String> preprintKeywords = new ArrayList<>();
        try (InputStream is = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(is);
            JsonNode tiers = root.path("tiers");
            loadTier(tiers.path("TOP_CONF"), VenueTier.TOP_CONF, aliasMap);
            loadTier(tiers.path("TOP_JOURNAL"), VenueTier.TOP_JOURNAL, aliasMap);
            for (JsonNode kw : root.path("fallbackRules").path("preprintKeywords")) {
                preprintKeywords.add(kw.asText().toLowerCase(Locale.ROOT));
            }
        }
        return new VenueClassifier(aliasMap, preprintKeywords);
    }

    @Bean
    public CitationAccelerationCalculator citationAccelerationCalculator() {
        return new CitationAccelerationCalculator();
    }

    private void loadTier(JsonNode arrayNode, VenueTier tier, Map<String, VenueTier> aliasMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode entry : arrayNode) {
            String canonical = entry.path("canonical").asText("").trim().toLowerCase(Locale.ROOT);
            if (!canonical.isEmpty()) {
                aliasMap.put(canonical, tier);
            }
            for (JsonNode alias : entry.path("aliases")) {
                String norm = alias.asText("").trim().toLowerCase(Locale.ROOT);
                if (!norm.isEmpty()) {
                    aliasMap.put(norm, tier);
                }
            }
        }
    }
}
