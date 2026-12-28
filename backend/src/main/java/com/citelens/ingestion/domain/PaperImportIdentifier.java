/*
 * @citelens-id: CL-ING-DOM-005
 * @citelens-feature: ingestion
 * @citelens-layer: domain
 * @citelens-pattern: ValueObject
 * @citelens-role: 실시간 Paper Import 입력 식별자(DOI·arXiv·OpenAlex·허용 HTTPS URL) 정규화 및 SSRF 선행 검증기
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-DOM-005.md
 * @citelens-depends-on: CL-PPR-DOM-001, CL-PPR-DOM-002, CL-SHR-DOM-002, CL-SHR-DOM-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.domain;

import com.citelens.paper.domain.ArxivId;
import com.citelens.paper.domain.Doi;
import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.SsrfUrlPolicy;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record PaperImportIdentifier(Kind kind, String normalizedId, String rawSourceUrlOrNull) {
    private static final int MAX_INPUT_LEN = 512;
    private static final Pattern SCHEME_PREFIX = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:");
    private static final Pattern DOI_PATTERN = Pattern.compile("^10\\.\\d{4,9}/\\S+$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ARXIV_MODERN = Pattern.compile("^\\d{4}\\.\\d{4,5}(?:v\\d+)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ARXIV_LEGACY = Pattern.compile("^[a-z-]+(?:\\.[a-z]{2})?/\\d{7}(?:v\\d+)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern OPENALEX_ID = Pattern.compile("^W[0-9]{1,32}$");
    private static final Pattern OPENALEX_PATH = Pattern.compile("^/(?:works/)?(W[0-9]{1,32})$");

    public enum Kind { DOI, ARXIV, OPENALEX }

    public static PaperImportIdentifier parse(String rawInput, SsrfUrlPolicy.DnsResolver dnsResolver) {
        if (rawInput == null || rawInput.isBlank()) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "identifier must not be blank");
        }
        String trimmed = rawInput.trim();
        if (trimmed.length() > MAX_INPUT_LEN) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "identifier exceeds max length (512)");
        }
        if (hasControlChars(trimmed)) {
            throw new DomainException(ErrorCode.SSRF_BLOCKED, "identifier contains forbidden control characters");
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("doi:")) {
            return fromDoi(trimmed, null);
        }
        if (lower.startsWith("arxiv:")) {
            return fromArxiv(trimmed.substring(6).trim(), null);
        }
        if (trimmed.contains("://") || SCHEME_PREFIX.matcher(trimmed).find()) {
            URI uri = SsrfUrlPolicy.validateExternalHttpsUri(trimmed, dnsResolver);
            return fromAllowlistedUri(uri, trimmed);
        }
        if (DOI_PATTERN.matcher(trimmed).matches()) {
            return fromDoi(trimmed, null);
        }
        if (OPENALEX_ID.matcher(trimmed).matches()) {
            return new PaperImportIdentifier(Kind.OPENALEX, trimmed, null);
        }
        if (ARXIV_MODERN.matcher(trimmed).matches() || ARXIV_LEGACY.matcher(trimmed).matches()) {
            return fromArxiv(trimmed, null);
        }
        throw new DomainException(
                ErrorCode.INVALID_REQUEST,
                "Unsupported identifier format (expected DOI, arXiv ID, OpenAlex ID, or allowlisted HTTPS URL)"
        );
    }

    private static PaperImportIdentifier fromAllowlistedUri(URI uri, String rawUrl) {
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath();
        if ("doi.org".equals(host) || "dx.doi.org".equals(host)) {
            String candidate = path.startsWith("/") ? path.substring(1) : path;
            if (!DOI_PATTERN.matcher(candidate).matches()) {
                throw new DomainException(ErrorCode.INVALID_REQUEST, "URL path does not contain a valid DOI");
            }
            return fromDoi(candidate, rawUrl);
        }
        if ("arxiv.org".equals(host) || "export.arxiv.org".equals(host)) {
            String id = extractArxivFromPath(path);
            return fromArxiv(id, rawUrl);
        }
        if ("api.openalex.org".equals(host)) {
            Matcher m = OPENALEX_PATH.matcher(path);
            if (!m.matches()) {
                throw new DomainException(ErrorCode.INVALID_REQUEST, "URL path does not match OpenAlex work ID");
            }
            return new PaperImportIdentifier(Kind.OPENALEX, m.group(1), rawUrl);
        }
        throw new DomainException(
                ErrorCode.INVALID_REQUEST,
                "Allowlisted host is not supported for direct identifier import: " + host
        );
    }

    private static String extractArxivFromPath(String path) {
        String candidate;
        if (path.startsWith("/abs/")) {
            candidate = path.substring(5);
        } else if (path.startsWith("/pdf/")) {
            candidate = path.substring(5);
            if (candidate.endsWith(".pdf")) {
                candidate = candidate.substring(0, candidate.length() - 4);
            }
        } else {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Unsupported arXiv URL path");
        }
        if (!ARXIV_MODERN.matcher(candidate).matches() && !ARXIV_LEGACY.matcher(candidate).matches()) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "URL path does not contain a valid arXiv ID");
        }
        return candidate;
    }

    private static PaperImportIdentifier fromDoi(String rawDoi, String rawUrl) {
        Doi doi;
        try {
            doi = new Doi(rawDoi);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Invalid DOI format");
        }
        if (doi.isArxivDoi()) {
            String axRaw = doi.extractArxivId()
                    .orElseThrow(() -> new DomainException(ErrorCode.INVALID_REQUEST, "Invalid arXiv DOI"));
            return fromArxiv(axRaw, rawUrl);
        }
        return new PaperImportIdentifier(Kind.DOI, doi.value(), rawUrl);
    }

    private static PaperImportIdentifier fromArxiv(String rawId, String rawUrl) {
        try {
            ArxivId parsed = ArxivId.parse(rawId);
            if (!ARXIV_MODERN.matcher(parsed.baseId()).matches()
                    && !ARXIV_LEGACY.matcher(parsed.baseId()).matches()) {
                throw new DomainException(ErrorCode.INVALID_REQUEST, "Invalid arXiv ID format");
            }
            return new PaperImportIdentifier(Kind.ARXIV, parsed.baseId(), rawUrl);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(ErrorCode.INVALID_REQUEST, "Invalid arXiv ID format");
        }
    }

    private static boolean hasControlChars(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c <= 0x1F || c == 0x7F || c == '\\') {
                return true;
            }
        }
        return false;
    }
}
