/*
 * @citelens-id: CL-SHR-DOM-004
 * @citelens-feature: shared
 * @citelens-layer: domain
 * @citelens-pattern: SecurityPolicy
 * @citelens-role: OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기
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
            "doi.org", "dx.doi.org", "arxiv.org", "export.arxiv.org",
            "api.openalex.org", "api.semanticscholar.org", "www.ebi.ac.uk"
    );
    private static final Pattern IPV4_NUMERIC_LITERAL = Pattern.compile(
            "^(?:0x[0-9a-f]+|\\d+)(?:\\.(?:0x[0-9a-f]+|\\d+)){0,3}$", Pattern.CASE_INSENSITIVE);

    @FunctionalInterface
    public interface DnsResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private SsrfUrlPolicy() {}

    public static URI validateExternalHttpsUri(String rawUrl, DnsResolver dnsResolver) {
        return validateWithCustomAllowlist(
                parseStrictUri(rawUrl), ALLOWED_EXTERNAL_HOSTS, false, Set.of(443), dnsResolver);
    }

    public static URI validateWithCustomAllowlist(
            URI uri, Set<String> allowedHosts, boolean allowHttp, DnsResolver dnsResolver
    ) {
        return validateWithCustomAllowlist(
                uri, allowedHosts, allowHttp, allowHttp ? Set.of(80, 443) : Set.of(443), dnsResolver);
    }

    public static URI validateWithCustomAllowlist(
            URI uri, Set<String> allowedHosts, boolean allowHttp,
            Set<Integer> allowedPorts, DnsResolver dnsResolver
    ) {
        if (uri == null || uri.getRawUserInfo() != null) {
            throw blocked("URL must not contain user info");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"https".equals(scheme) && !(allowHttp && "http".equals(scheme))) {
            throw blocked("Only allowed schemes are permitted");
        }
        int effectivePort = uri.getPort() == -1 ? ("https".equals(scheme) ? 443 : 80) : uri.getPort();
        if (allowedPorts == null || !allowedPorts.contains(effectivePort)) {
            throw blocked("Target port is not permitted");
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
        if (trimmed.isEmpty() || trimmed.length() > 2_048 || hasControlOrBackslash(trimmed)) {
            throw blocked("URL syntax or length is invalid");
        }
        try {
            return URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw blocked("URL syntax is invalid");
        }
    }

    public static boolean isBlockedAddress(InetAddress addr) {
        if (addr == null || addr.isAnyLocalAddress() || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress() || addr.isSiteLocalAddress() || addr.isMulticastAddress()) {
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
            if ((!"http".equals(scheme) && !"https".equals(scheme))
                    || uri.getHost() == null || uri.getHost().isBlank() || uri.getRawUserInfo() != null) {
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
        return a == 0 || a == 10 || a == 127 || a >= 240
                || (a == 100 && c >= 64 && c <= 127)
                || (a == 169 && c == 254)
                || (a == 172 && c >= 16 && c <= 31)
                || (a == 192 && c == 168)
                || (a == 192 && c == 0 && (d == 0 || d == 2))
                || (a == 198 && (c == 18 || c == 19))
                || (a == 198 && c == 51 && d == 100)
                || (a == 203 && c == 0 && d == 113);
    }

    private static boolean isBlockedIpv6(byte[] b) {
        int b0 = b[0] & 0xFF;
        int b1 = b[1] & 0xFF;
        int b2 = b[2] & 0xFF;
        int b3 = b[3] & 0xFF;
        boolean prefix10Zero = true;
        for (int i = 0; i < 10; i++) {
            if (b[i] != 0) {
                prefix10Zero = false;
                break;
            }
        }
        // ::ffff:0:0/96 (IPv4-mapped) or ::/96 (IPv4-compatible, incl. :: and ::1)
        if (prefix10Zero && (((b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF)
                || (b[10] == 0 && b[11] == 0))) {
            return isBlockedIpv4(new byte[]{b[12], b[13], b[14], b[15]});
        }
        // ::ffff:0:0:0/96 (translated), NAT64 (64:ff9b::/96, 64:ff9b:1::/48), 6to4, Teredo, doc, discard
        return (b0 == 0 && b1 == 0 && b2 == 0 && b3 == 0 && (b[8] & 0xFF) == 0xFF && (b[9] & 0xFF) == 0xFF)
                || (b0 == 0x00 && b1 == 0x64 && b2 == 0xFF && b3 == 0x9B)
                || (b0 == 0x20 && b1 == 0x02)
                || (b0 == 0x20 && b1 == 0x01 && ((b2 == 0x00 && b3 == 0x00) || (b2 == 0x0D && b3 == 0xB8)))
                || (b0 == 0x01 && b1 == 0x00 && b2 == 0x00 && b3 == 0x00)
                || (b0 & 0xFE) == 0xFC || (b0 == 0xFE && (b1 & 0xC0) == 0x80) || b0 == 0xFF;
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
