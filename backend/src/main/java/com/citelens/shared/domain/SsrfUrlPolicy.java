/*
 * @citelens-id: CL-SHR-DOM-004
 * @citelens-feature: shared
 * @citelens-layer: domain
 * @citelens-pattern: SecurityPolicy
 * @citelens-role: OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IP 차단) 및 안전 URL 정제기
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-DOM-004.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003
 */
package com.citelens.shared.domain;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class SsrfUrlPolicy {
    public static final Set<String> ALLOWED_EXTERNAL_HOSTS = Set.of(
            "doi.org",
            "dx.doi.org",
            "arxiv.org",
            "export.arxiv.org",
            "api.openalex.org",
            "api.semanticscholar.org",
            "www.ebi.ac.uk"
    );

    private static final Pattern IPV4_NUMERIC_LITERAL = Pattern.compile(
            "^(?:0x[0-9a-f]+|\\d+)(?:\\.(?:0x[0-9a-f]+|\\d+)){0,3}$",
            Pattern.CASE_INSENSITIVE
    );

    @FunctionalInterface
    public interface DnsResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private SsrfUrlPolicy() {}

    public static URI validateExternalHttpsUri(String rawUrl, DnsResolver dnsResolver) {
        URI uri = parseStrictUri(rawUrl);
        return validateWithCustomAllowlist(uri, ALLOWED_EXTERNAL_HOSTS, false, dnsResolver);
    }

    public static URI validateWithCustomAllowlist(
            URI uri, Set<String> allowedHosts, boolean allowHttp, DnsResolver dnsResolver
    ) {
        if (uri == null || uri.getRawUserInfo() != null) {
            throw blocked("URL must not contain user info");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        boolean schemeOk = "https".equals(scheme) || (allowHttp && "http".equals(scheme));
        if (!schemeOk) {
            throw blocked("Only allowed schemes are permitted");
        }
        int port = uri.getPort();
        if (!allowHttp && port != -1 && port != 443) {
            throw blocked("Only standard HTTPS port 443 is permitted");
        }
        String rawHost = uri.getHost();
        if (rawHost == null || rawHost.isBlank() || rawHost.endsWith(".")) {
            throw blocked("URL host is invalid or missing");
        }
        String host = rawHost.toLowerCase(Locale.ROOT);
        if (isIpLiteral(host)) {
            throw blocked("Direct IP literal hosts are not permitted");
        }
        if (allowedHosts == null || !allowedHosts.contains(host)) {
            throw blocked("Host is not in the external academic allowlist");
        }
        validateResolvedAddresses(host, dnsResolver);
        return uri;
    }

    public static URI parseStrictUri(String rawUrl) {
        if (rawUrl == null) {
            throw blocked("URL must not be null");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.isEmpty() || trimmed.length() > 2_048) {
            throw blocked("URL length is out of bounds");
        }
        if (hasControlOrBackslash(trimmed)) {
            throw blocked("URL contains forbidden control or escape characters");
        }
        try {
            return URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw blocked("URL syntax is invalid");
        }
    }

    public static boolean isBlockedAddress(InetAddress addr) {
        if (addr == null) {
            return true;
        }
        if (addr.isAnyLocalAddress() || addr.isLoopbackAddress() || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress() || addr.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = addr.getAddress();
        if (addr instanceof Inet4Address && bytes.length == 4) {
            return isBlockedIpv4(bytes);
        }
        if (addr instanceof Inet6Address && bytes.length == 16) {
            return isBlockedIpv6(bytes);
        }
        return true;
    }

    public static String sanitizeDisplayHttpUrl(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || hasControlOrBackslash(trimmed)) {
            return null;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }
            if (uri.getHost() == null || uri.getHost().isBlank() || uri.getRawUserInfo() != null) {
                return null;
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static void validateResolvedAddresses(String host, DnsResolver dnsResolver) {
        InetAddress[] addresses;
        try {
            addresses = dnsResolver.resolve(host);
        } catch (UnknownHostException ex) {
            throw blocked("Target host could not be resolved");
        }
        if (addresses == null || addresses.length == 0) {
            throw blocked("Target host resolved to no addresses");
        }
        for (InetAddress address : addresses) {
            if (isBlockedAddress(address)) {
                throw blocked("Target host resolved to a restricted network address");
            }
        }
    }

    private static boolean isBlockedIpv4(byte[] b) {
        int a = b[0] & 0xFF;
        int c = b[1] & 0xFF;
        int d = b[2] & 0xFF;
        if (a == 0 || a == 10 || a == 127 || a >= 240) {
            return true;
        }
        if (a == 100 && c >= 64 && c <= 127) {
            return true;
        }
        if (a == 169 && c == 254) {
            return true;
        }
        if (a == 172 && c >= 16 && c <= 31) {
            return true;
        }
        if (a == 192 && c == 168) {
            return true;
        }
        if (a == 192 && c == 0 && (d == 0 || d == 2)) {
            return true;
        }
        if (a == 198 && (c == 18 || c == 19)) {
            return true;
        }
        if (a == 198 && c == 51 && d == 100) {
            return true;
        }
        return a == 203 && c == 0 && d == 113;
    }

    private static boolean isBlockedIpv6(byte[] b) {
        // IPv4-mapped IPv6 (::ffff:0:0/96)
        boolean ipv4Mapped = true;
        for (int i = 0; i < 10; i++) {
            if (b[i] != 0) {
                ipv4Mapped = false;
                break;
            }
        }
        if (ipv4Mapped && (b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF) {
            return isBlockedIpv4(new byte[]{b[12], b[13], b[14], b[15]});
        }
        int first = b[0] & 0xFF;
        int second = b[1] & 0xFF;
        // :: or ::1
        boolean allZeroPrefix = true;
        for (int i = 0; i < 15; i++) {
            if (b[i] != 0) {
                allZeroPrefix = false;
                break;
            }
        }
        if (allZeroPrefix && ((b[15] & 0xFF) == 0 || (b[15] & 0xFF) == 1)) {
            return true;
        }
        // fc00::/7 (ULA), fe80::/10 (link-local), ff00::/8 (multicast)
        return (first & 0xFE) == 0xFC || (first == 0xFE && (second & 0xC0) == 0x80) || first == 0xFF;
    }

    private static boolean isIpLiteral(String host) {
        return host.startsWith("[") || host.endsWith("]") || host.indexOf(':') >= 0
                || IPV4_NUMERIC_LITERAL.matcher(host).matches();
    }

    private static boolean hasControlOrBackslash(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c <= 0x20 || c == 0x7F || c == '\\') {
                return true;
            }
        }
        return false;
    }

    private static DomainException blocked(String message) {
        return new DomainException(ErrorCode.SSRF_BLOCKED, message);
    }
}
