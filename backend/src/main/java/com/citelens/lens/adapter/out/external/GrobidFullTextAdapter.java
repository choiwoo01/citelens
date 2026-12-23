/*
 * @citelens-id: CL-LNS-AOU-003
 * @citelens-feature: lens
 * @citelens-layer: adapter-out
 * @citelens-pattern: ExternalParserAdapter
 * @citelens-role: OA PDF 인메모리 조회·GROBID TEI XML 파싱(XXE 방어·CircuitBreaker·Bulkhead) 어댑터
 * @citelens-reqs: FR-402, NFR-05, NFR-07
 * @citelens-doc: docs/code-map/modules/lens/CL-LNS-AOU-003.md
 * @citelens-depends-on: CL-LNS-DOM-006, CL-LNS-DOM-009, CL-LNS-POU-004, CL-SHR-CFG-003
 */
package com.citelens.lens.adapter.out.external;

import com.citelens.lens.application.port.out.FullTextSourcePort;
import com.citelens.lens.domain.FullTextCandidate;
import com.citelens.lens.domain.IndexedDocument;
import com.citelens.shared.config.CiteLensRuntimeProperties;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Component
@Order(2)
public class GrobidFullTextAdapter implements FullTextSourcePort {
    private static final Logger log = LoggerFactory.getLogger(GrobidFullTextAdapter.class);
    private static final int MAX_PDF_BYTES = 15 * 1024 * 1024;
    private static final Pattern SENTENCE_SPLIT = Pattern.compile("(?<=[.!?])\\s+");

    private final RestClient restClient;
    private final CiteLensRuntimeProperties properties;
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public GrobidFullTextAdapter(RestClient.Builder builder, CiteLensRuntimeProperties properties) {
        int timeoutMs = Math.max(1_000, properties.grobid().timeoutMs());
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.min(5_000, timeoutMs));
        factory.setReadTimeout(timeoutMs);
        this.restClient = builder.requestFactory(factory).build();
        this.properties = properties;
        this.circuitBreaker = CircuitBreaker.of("grobidParser", CircuitBreakerConfig.custom()
                .failureRateThreshold(50f).slidingWindowSize(6).minimumNumberOfCalls(2)
                .waitDurationInOpenState(Duration.ofSeconds(30)).build());
        this.bulkhead = Bulkhead.of("grobidParser", BulkheadConfig.custom()
                .maxConcurrentCalls(2).maxWaitDuration(Duration.ofSeconds(2)).build());
    }

    @Override
    public String sourceName() {
        return "grobid-tei";
    }

    @Override
    public boolean supports(FullTextCandidate candidate) {
        return properties.grobid().enabled()
                && candidate.oaPdfUrl() != null && !candidate.oaPdfUrl().isBlank();
    }

    @Override
    public Optional<IndexedDocument> fetchIndexedFullText(FullTextCandidate candidate) {
        try {
            return bulkhead.executeSupplier(() -> circuitBreaker.executeSupplier(() -> parseSafely(candidate)));
        } catch (RuntimeException ex) {
            log.warn("GROBID fallback to abstract for paper={}: {}",
                    candidate.paperId().value(), ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Optional<IndexedDocument> parseSafely(FullTextCandidate candidate) {
        byte[] pdfBytes = restClient.get()
                .uri(candidate.oaPdfUrl())
                .header("User-Agent", properties.academic().resolvePoliteUserAgent())
                .retrieve()
                .body(byte[].class);
        if (pdfBytes == null || pdfBytes.length == 0 || pdfBytes.length > MAX_PDF_BYTES) {
            return Optional.empty();
        }
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("input", new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return "paper.pdf";
            }
        });
        body.add("segmentSentences", "1");
        String teiXml = restClient.post()
                .uri(properties.grobid().baseUrl() + "/api/processFulltextDocument")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(String.class);
        if (teiXml == null || teiXml.isBlank()) {
            return Optional.empty();
        }
        List<IndexedDocument.Sentence> sentences = parseTeiXml(teiXml);
        return sentences.isEmpty()
                ? Optional.empty()
                : Optional.of(IndexedDocument.of(candidate.paperId(), candidate.title(), "FULL_TEXT_VERIFIED", sentences));
    }

    private List<IndexedDocument.Sentence> parseTeiXml(String xml) {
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
            NodeList divs = bodyEl.getElementsByTagName("div");
            for (int i = 0; i < divs.getLength(); i++) {
                Element div = (Element) divs.item(i);
                NodeList heads = div.getElementsByTagName("head");
                String sectionTitle = heads.getLength() > 0 ? heads.item(0).getTextContent().trim() : "Section " + (i + 1);
                int secIdx = i + 1;
                int sentIdx = 1;
                NodeList sNodes = div.getElementsByTagName("s");
                if (sNodes.getLength() > 0) {
                    for (int j = 0; j < sNodes.getLength(); j++) {
                        String text = sNodes.item(j).getTextContent().trim();
                        if (!text.isEmpty()) {
                            out.add(new IndexedDocument.Sentence(String.format("sec%d_s%02d", secIdx, sentIdx++), sectionTitle, text));
                        }
                    }
                } else {
                    NodeList pNodes = div.getElementsByTagName("p");
                    for (int j = 0; j < pNodes.getLength(); j++) {
                        for (String part : SENTENCE_SPLIT.split(pNodes.item(j).getTextContent().trim())) {
                            String cleaned = part.trim();
                            if (!cleaned.isEmpty()) {
                                out.add(new IndexedDocument.Sentence(String.format("sec%d_s%02d", secIdx, sentIdx++), sectionTitle, cleaned));
                            }
                        }
                    }
                }
            }
            return out;
        } catch (Exception ex) {
            throw new IllegalStateException("TEI XML parse failed", ex);
        }
    }
}
