/*
 * @citelens-id: CL-LNS-AOU-004
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalParserAdapter
 * @citelens-role: Europe PMC OA JATS Full-Text XML 파싱(XXE 방어·CircuitBreaker) 어댑터
 * @citelens-reqs: FR-402, NFR-05, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-004.md
 * @citelens-depends-on: CL-LNS-DOM-006, CL-LNS-DOM-009, CL-LNS-POU-004, CL-SHR-CFG-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.FullTextSourcePort;
import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.IndexedDocument;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Component
@Order(1)
public class EuropePmcFullTextAdapter implements FullTextSourcePort {
    private static final Logger log = LoggerFactory.getLogger(EuropePmcFullTextAdapter.class);
    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?])\\s+");

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final CircuitBreaker circuitBreaker;

    public EuropePmcFullTextAdapter(RestClient.Builder builder, CiteLensRuntimeProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(8_000);
        this.restClient = builder.requestFactory(factory).build();
        this.properties = properties;
        this.circuitBreaker = CircuitBreaker.of("europePmcJats", CircuitBreakerConfig.custom()
                .failureRateThreshold(50f).slidingWindowSize(6).minimumNumberOfCalls(2)
                .waitDurationInOpenState(Duration.ofSeconds(30)).build());
    }

    @Override
    public String sourceName() {
        return "europe-pmc-jats";
    }

    @Override
    public boolean supports(FullTextCandidate candidate) {
        return properties.academic().europePmc().enabled()
                && candidate.pmcid() != null && !candidate.pmcid().isBlank();
    }

    @Override
    public Optional<IndexedDocument> fetchIndexedFullText(FullTextCandidate candidate) {
        try {
            return circuitBreaker.executeSupplier(() -> fetchAndParse(candidate));
        } catch (RuntimeException ex) {
            log.warn("Europe PMC JATS fallback for paper={} pmcid={}: {}",
                    candidate.paperId().value(), candidate.pmcid(), ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Optional<IndexedDocument> fetchAndParse(FullTextCandidate candidate) {
        String xml = restClient.get()
                .uri(properties.academic().europePmc().baseUrl() + "/{pmcid}/fullTextXML", candidate.pmcid().trim())
                .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                .retrieve()
                .body(String.class);
        if (xml == null || xml.isBlank()) {
            return Optional.empty();
        }
        List<IndexedDocument.Sentence> sentences = parseJatsXml(xml);
        return sentences.isEmpty()
                ? Optional.empty()
                : Optional.of(IndexedDocument.of(candidate.paperId(), candidate.title(), "FULL_TEXT_VERIFIED", sentences));
    }

    private List<IndexedDocument.Sentence> parseJatsXml(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

            List<IndexedDocument.Sentence> out = new ArrayList<>();
            NodeList bodyList = doc.getElementsByTagName("body");
            if (bodyList.getLength() == 0) {
                return out;
            }
            Element bodyEl = (Element) bodyList.item(0);
            NodeList sections = bodyEl.getElementsByTagName("sec");
            for (int i = 0; i < sections.getLength(); i++) {
                Element sec = (Element) sections.item(i);
                NodeList titles = sec.getElementsByTagName("title");
                String sectionTitle = titles.getLength() > 0 ? titles.item(0).getTextContent().trim() : "Section " + (i + 1);
                int secIdx = i + 1;
                int sentIdx = 1;
                NodeList pNodes = sec.getElementsByTagName("p");
                for (int j = 0; j < pNodes.getLength(); j++) {
                    String paragraph = pNodes.item(j).getTextContent().trim();
                    for (String part : SENTENCE_SPLIT.split(paragraph)) {
                        String cleaned = part.trim();
                        if (!cleaned.isEmpty()) {
                            out.add(new IndexedDocument.Sentence(String.format("sec%d_s%02d", secIdx, sentIdx++), sectionTitle, cleaned));
                        }
                    }
                }
            }
            return out;
        } catch (Exception ex) {
            throw new IllegalStateException("JATS XML parse failed", ex);
        }
    }
}
