/*
 * @citelens-id: CL-ING-DOM-003
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: seed-60-papers.json 기반 분야별 arXiv ID 시드 카탈로그 및 선택 해석기
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-003.md
 * @citelens-depends-on: none
 */
package com.citelens.ingestion.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record SeedCatalog(Map<String, List<String>> arxivIdsByDomain) {
    public static final int MAX_SEED_LIMIT = 60;

    public SeedCatalog {
        if (arxivIdsByDomain == null || arxivIdsByDomain.isEmpty()) {
            throw new IllegalArgumentException("SeedCatalog must contain at least one domain");
        }
        Map<String, List<String>> copied = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : arxivIdsByDomain.entrySet()) {
            String domain = entry.getKey();
            if (domain == null || domain.isBlank()) {
                throw new IllegalArgumentException("Seed domain name must not be blank");
            }
            List<String> ids = entry.getValue() == null ? List.of() : List.copyOf(entry.getValue());
            copied.put(domain.trim(), ids);
        }
        arxivIdsByDomain = Collections.unmodifiableMap(copied);
    }

    public List<String> availableDomains() {
        return List.copyOf(arxivIdsByDomain.keySet());
    }

    public int totalSeeds() {
        Set<String> unique = new LinkedHashSet<>();
        for (List<String> ids : arxivIdsByDomain.values()) {
            unique.addAll(ids);
        }
        return unique.size();
    }

    public ResolvedSeeds resolve(List<String> requestedDomains, int limit) {
        if (limit < 1 || limit > MAX_SEED_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_SEED_LIMIT);
        }
        List<String> domainsToUse = new ArrayList<>();
        if (requestedDomains == null || requestedDomains.isEmpty()) {
            domainsToUse.addAll(arxivIdsByDomain.keySet());
        } else {
            for (String raw : requestedDomains) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                String domain = raw.trim();
                if (!arxivIdsByDomain.containsKey(domain)) {
                    throw new IllegalArgumentException("Unknown seed domain: " + domain);
                }
                if (!domainsToUse.contains(domain)) {
                    domainsToUse.add(domain);
                }
            }
            if (domainsToUse.isEmpty()) {
                domainsToUse.addAll(arxivIdsByDomain.keySet());
            }
        }
        Set<String> selected = new LinkedHashSet<>();
        for (String domain : domainsToUse) {
            for (String id : arxivIdsByDomain.get(domain)) {
                if (selected.size() >= limit) {
                    break;
                }
                selected.add(id);
            }
            if (selected.size() >= limit) {
                break;
            }
        }
        return new ResolvedSeeds(List.copyOf(selected), List.copyOf(domainsToUse));
    }

    public record ResolvedSeeds(List<String> arxivIds, List<String> domainsUsed) {}
}
