/*
 * @citelens-id: CL-ING-AOU-017
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: SecurityHttpClient
 * @citelens-role: Redirect.NEVER·수동 최대 2홉 검증·DNS 사설/메타 IP 차단·5MB/25MB 응답 상한 HTTP 클라이언트
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-017.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.SsrfUrlPolicy;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class SsrfSafeHttpClient {
    public static final int MAX_METADATA_BYTES = 5 * 1024 * 1024;
    public static final int MAX_PDF_BYTES = 25 * 1024 * 1024;
    public static final int MAX_REDIRECT_HOPS = 2;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(8);

    private final HttpClient httpClient;

    public SsrfSafeHttpClient() {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    public byte[] fetchExternalBytes(String rawUrl, int maxBytes, SsrfUrlPolicy.DnsResolver dnsResolver) {
        URI initial = SsrfUrlPolicy.validateExternalHttpsUri(rawUrl, dnsResolver);
        return fetchWithPolicy(
                initial, maxBytes, MAX_REDIRECT_HOPS,
                SsrfUrlPolicy.ALLOWED_EXTERNAL_HOSTS, false, dnsResolver
        );
    }

    public byte[] fetchWithPolicy(
            URI initialUri,
            int maxBytes,
            int maxRedirects,
            Set<String> allowedHosts,
            boolean allowHttp,
            SsrfUrlPolicy.DnsResolver dnsResolver
    ) {
        URI current = SsrfUrlPolicy.validateWithCustomAllowlist(initialUri, allowedHosts, allowHttp, dnsResolver);
        for (int hop = 0; hop <= maxRedirects; hop++) {
            HttpRequest req = HttpRequest.newBuilder(current)
                    .GET()
                    .timeout(READ_TIMEOUT)
                    .header("User-Agent", "CiteLens/0.1")
                    .build();
            HttpResponse<InputStream> resp = send(req);
            int status = resp.statusCode();
            if (isRedirect(status)) {
                closeQuietly(resp.body());
                if (hop >= maxRedirects) {
                    throw new DomainException(
                            ErrorCode.SSRF_BLOCKED, "Exceeded maximum redirect hops (" + maxRedirects + ")"
                    );
                }
                String location = resp.headers().firstValue("Location")
                        .orElseThrow(() -> new DomainException(ErrorCode.SSRF_BLOCKED, "Redirect missing Location"));
                URI nextRaw = resolveRedirectUri(current, location);
                current = SsrfUrlPolicy.validateWithCustomAllowlist(nextRaw, allowedHosts, allowHttp, dnsResolver);
                continue;
            }
            if (status < 200 || status >= 300) {
                closeQuietly(resp.body());
                throw new DomainException(
                        ErrorCode.EXTERNAL_SOURCE_ERROR, "External HTTP request failed (status=" + status + ")"
                );
            }
            return readBounded(resp.body(), maxBytes);
        }
        throw new DomainException(ErrorCode.SSRF_BLOCKED, "Redirect validation aborted");
    }

    private HttpResponse<InputStream> send(HttpRequest req) {
        try {
            return httpClient.send(req, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "External HTTP request interrupted", ex);
        } catch (IOException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "External HTTP transport error", ex);
        }
    }

    private byte[] readBounded(InputStream body, int maxBytes) {
        try (InputStream in = body; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int total = 0;
            int read;
            while ((read = in.read(buf)) != -1) {
                total += read;
                if (total > maxBytes) {
                    throw new DomainException(
                            ErrorCode.UNPROCESSABLE_ENTITY,
                            "External response exceeded maximum allowed bytes (" + maxBytes + ")"
                    );
                }
                out.write(buf, 0, read);
            }
            return out.toByteArray();
        } catch (DomainException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "Failed reading external response body", ex);
        }
    }

    private URI resolveRedirectUri(URI current, String location) {
        URI parsed = SsrfUrlPolicy.parseStrictUri(location);
        return parsed.isAbsolute() ? parsed : current.resolve(parsed);
    }

    private boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (IOException ignored) {
                // ignore close errors on discarded redirect bodies
            }
        }
    }
}
