/*
 * @citelens-id: CL-ING-AOU-018
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: XmlAclParser
 * @citelens-role: XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-018.md
 * @citelens-depends-on: CL-PPR-DOM-002, CL-PPR-DOM-003, CL-PPR-DOM-004, CL-PPR-DOM-011, CL-PPR-DOM-012, CL-PPR-DOM-013, CL-PPR-DOM-014, CL-PPR-DOM-016
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.paper.domain.ArxivId;
import com.citelens.paper.domain.DocumentType;
import com.citelens.paper.domain.DomainProfile;
import com.citelens.paper.domain.ExternalIdType;
import com.citelens.paper.domain.NormalizedPaperDraft;
import com.citelens.paper.domain.PaperIntegrityMetadata;
import com.citelens.paper.domain.ReviewStatus;
import com.citelens.paper.domain.VenueTier;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

@Component
public class ArxivAtomDraftParser {
    private static final Logger log = LoggerFactory.getLogger(ArxivAtomDraftParser.class);
    private static final int MAX_XML_BYTES = 5 * 1024 * 1024;
    private static final Pattern ARXIV_VALID = Pattern.compile(
            "^(?:\\d{4}\\.\\d{4,5}|[a-z-]+(?:\\.[a-z]{2})?/\\d{7})$", Pattern.CASE_INSENSITIVE);

    public Optional<NormalizedPaperDraft> parse(String atomXml, String fallbackArxivId) {
        if (atomXml == null || atomXml.isBlank() || fallbackArxivId == null || fallbackArxivId.isBlank()) {
            return Optional.empty();
        }
        byte[] bytes = atomXml.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_XML_BYTES) {
            log.warn("Rejected oversized arXiv Atom XML ({} bytes)", bytes.length);
            return Optional.empty();
        }
        try {
            Document doc = parseSecurely(bytes);
            NodeList entries = doc.getElementsByTagName("entry");
            if (entries.getLength() == 0) {
                return Optional.empty();
            }
            Element entry = (Element) entries.item(0);
            String idRaw = childText(entry, "id");
            if (idRaw.startsWith("http://arxiv.org/api/errors") || idRaw.startsWith("https://arxiv.org/api/errors")
                    || !idRaw.contains("/abs/")) {
                return Optional.empty();
            }
            ArxivId expected = ArxivId.parse(fallbackArxivId);
            ArxivId parsedId = ArxivId.parse(idRaw);
            if (!ARXIV_VALID.matcher(parsedId.baseId()).matches()
                    || !expected.baseId().equalsIgnoreCase(parsedId.baseId())) {
                return Optional.empty();
            }
            String title = collapseWs(childText(entry, "title"));
            if (title.isEmpty()) {
                return Optional.empty();
            }
            String abstractText = collapseWs(childText(entry, "summary"));
            LocalDate publishedDate = parseDatePrefix(childText(entry, "published"));
            Integer year = publishedDate != null ? publishedDate.getYear() : null;
            List<String> categories = extractCategories(entry);
            DomainProfile profile = inferDomainProfile(categories);

            Map<ExternalIdType, String> extIds = new EnumMap<>(ExternalIdType.class);
            extIds.put(ExternalIdType.ARXIV, parsedId.baseId());
            PaperIntegrityMetadata integrity = new PaperIntegrityMetadata(
                    profile, null, null, List.of(), DocumentType.PREPRINT,
                    ReviewStatus.PREPRINT, null, null, null, null, null
            );
            return Optional.of(new NormalizedPaperDraft(
                    title, abstractText.isEmpty() ? null : abstractText, publishedDate, year,
                    parsedId.version(), "arXiv", VenueTier.PREPRINT_ONLY, categories, false, null,
                    true, "https://arxiv.org/pdf/" + parsedId.baseId() + ".pdf", null,
                    0, 0, BigDecimal.ZERO, extIds, List.of(), integrity, List.of()
            ));
        } catch (Exception ex) {
            log.warn("Rejected or failed arXiv Atom XML parse for {}: {}", fallbackArxivId, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Document parseSecurely(byte[] bytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        factory.setXIncludeAware(false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }

    private List<String> extractCategories(Element entry) {
        List<String> categories = new ArrayList<>();
        NodeList catNodes = entry.getElementsByTagName("category");
        for (int i = 0; i < catNodes.getLength() && categories.size() < 5; i++) {
            String term = ((Element) catNodes.item(i)).getAttribute("term").trim();
            if (!term.isEmpty()) {
                categories.add(term);
            }
        }
        return categories;
    }

    private DomainProfile inferDomainProfile(List<String> categories) {
        for (String c : categories) {
            if (c.startsWith("q-bio.")) {
                return DomainProfile.BIOMED_HEALTH;
            }
            if (c.startsWith("cs.") || "stat.ML".equalsIgnoreCase(c)) {
                return DomainProfile.CS_AI;
            }
        }
        return DomainProfile.GENERAL;
    }

    private String childText(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    private LocalDate parseDatePrefix(String iso) {
        if (iso == null || iso.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(iso.substring(0, 10));
        } catch (Exception ex) {
            return null;
        }
    }

    private String collapseWs(String text) {
        return text == null ? "" : text.replaceAll("\\s+", " ").trim();
    }
}
