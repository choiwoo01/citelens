/*
 * @citelens-id: CL-ING-AOU-017
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-out
 * @citelens-pattern: SecurityHttpClient
 * @citelens-role: Redirect.NEVER·수동 2홉 검증·포트 화이트리스트·Content-Length/BodySubscriber 상한 HTTP 클라이언트
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AOU-017.md
 * @citelens-depends-on: CL-SHR-DOM-002, CL-SHR-DOM-003, CL-SHR-DOM-004
 */
package com.citelens.ingestion.adapter.out.external;

import com.citelens.shared.domain.DomainException;
import com.citelens.shared.domain.ErrorCode;
import com.citelens.shared.domain.SsrfUrlPolicy;
import java.io.ByteArrayOutputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.stereotype.Component;

@Component
public class SsrfSafeHttpClient {
    public static final int MAX_METADATA_BYTES = 5 * 1024 * 1024;
    public static final int MAX_PDF_BYTES = 25 * 1024 * 1024;
    public static final int MAX_REDIRECT_HOPS = 2;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(8);
    private static final Set<String> LOCAL_TEST_HOSTS = Set.of("localhost");

    private final HttpClient httpClient;

    public SsrfSafeHttpClient() {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    public byte[] fetchExternalBytes(String rawUrl, int maxBytes, SsrfUrlPolicy.DnsResolver dnsResolver) {
        return fetchExternalBytes(rawUrl, maxBytes, "CiteLens/0.1", dnsResolver);
    }

    public byte[] fetchExternalBytes(
            String rawUrl, int maxBytes, String userAgent, SsrfUrlPolicy.DnsResolver dnsResolver
    ) {
        URI initial = SsrfUrlPolicy.validateExternalHttpsUri(rawUrl, dnsResolver);
        return executeRedirects(
                initial, maxBytes, MAX_REDIRECT_HOPS,
                SsrfUrlPolicy.ALLOWED_EXTERNAL_HOSTS, false, Set.of(443), userAgent, dnsResolver, false
        );
    }

    public byte[] fetchConfiguredEndpointBytes(
            URI targetUri, URI configuredBaseUri, int maxBytes,
            String userAgent, SsrfUrlPolicy.DnsResolver dnsResolver
    ) {
        String baseHost = configuredBaseUri.getHost() == null ? "" : configuredBaseUri.getHost().toLowerCase(Locale.ROOT);
        if (SsrfUrlPolicy.ALLOWED_EXTERNAL_HOSTS.contains(baseHost)) {
            return fetchExternalBytes(targetUri.toString(), maxBytes, userAgent, dnsResolver);
        }
        // Only local server-configured loopback endpoints (e.g. WireMock tests) may bypass public DNS/HTTPS.
        if (!LOCAL_TEST_HOSTS.contains(baseHost)) {
            throw new DomainException(ErrorCode.SSRF_BLOCKED, "Configured base host is not allowlisted");
        }
        int basePort = configuredBaseUri.getPort() == -1
                ? ("https".equalsIgnoreCase(configuredBaseUri.getScheme()) ? 443 : 80)
                : configuredBaseUri.getPort();
        boolean allowHttp = "http".equalsIgnoreCase(configuredBaseUri.getScheme());
        return executeRedirects(
                targetUri, maxBytes, MAX_REDIRECT_HOPS,
                Set.of(baseHost), allowHttp, Set.of(basePort), userAgent, dnsResolver, true
        );
    }

    public byte[] fetchWithPolicy(
            URI initialUri, int maxBytes, int maxRedirects,
            Set<String> allowedHosts, boolean allowHttp, SsrfUrlPolicy.DnsResolver dnsResolver
    ) {
        int port = initialUri.getPort();
        Set<Integer> ports = !allowHttp ? Set.of(443)
                : (port == -1 || port == 80 || port == 443) ? Set.of(80, 443) : Set.of(80, 443, port);
        return executeRedirects(
                initialUri, maxBytes, maxRedirects, allowedHosts, allowHttp, ports, "CiteLens/0.1", dnsResolver, false
        );
    }

    private byte[] executeRedirects(
            URI initialUri, int maxBytes, int maxRedirects, Set<String> allowedHosts,
            boolean allowHttp, Set<Integer> allowedPorts, String userAgent,
            SsrfUrlPolicy.DnsResolver dnsResolver, boolean skipDnsForLoopbackTest
    ) {
        SsrfUrlPolicy.DnsResolver activeResolver = skipDnsForLoopbackTest
                ? h -> new InetAddress[]{InetAddress.getByName("93.184.216.34")}
                : dnsResolver;
        URI current = SsrfUrlPolicy.validateWithCustomAllowlist(
                initialUri, allowedHosts, allowHttp, allowedPorts, activeResolver);
        String ua = (userAgent == null || userAgent.isBlank()) ? "CiteLens/0.1" : userAgent.trim();
        for (int hop = 0; hop <= maxRedirects; hop++) {
            HttpRequest req = HttpRequest.newBuilder(current)
                    .GET().timeout(READ_TIMEOUT).header("User-Agent", ua).build();
            HttpResponse<byte[]> resp = sendBounded(req, maxBytes);
            int status = resp.statusCode();
            if (isRedirect(status)) {
                if (hop >= maxRedirects) {
                    throw new DomainException(ErrorCode.SSRF_BLOCKED, "Exceeded maximum redirect hops (" + maxRedirects + ")");
                }
                String location = resp.headers().firstValue("Location")
                        .orElseThrow(() -> new DomainException(ErrorCode.SSRF_BLOCKED, "Redirect missing Location"));
                URI nextRaw = resolveRedirectUri(current, location);
                current = SsrfUrlPolicy.validateWithCustomAllowlist(
                        nextRaw, allowedHosts, allowHttp, allowedPorts, activeResolver);
                continue;
            }
            if (status < 200 || status >= 300) {
                throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "External HTTP request failed (status=" + status + ")");
            }
            return resp.body() == null ? new byte[0] : resp.body();
        }
        throw new DomainException(ErrorCode.SSRF_BLOCKED, "Redirect validation aborted");
    }

    private HttpResponse<byte[]> sendBounded(HttpRequest req, int maxBytes) {
        AtomicBoolean tooLarge = new AtomicBoolean(false);
        try {
            // Bounded BodySubscriber enforces both maxBytes and overall HttpRequest timeout across body streaming.
            return httpClient.send(req, info -> {
                long declared = info.headers().firstValueAsLong("Content-Length").orElse(-1L);
                if (declared > maxBytes) {
                    tooLarge.set(true);
                    return rejectedSubscriber(maxBytes);
                }
                return new BoundedByteSubscriber(maxBytes, tooLarge);
            });
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            if (tooLarge.get()) {
                throw new DomainException(
                        ErrorCode.UNPROCESSABLE_ENTITY,
                        "External response exceeded maximum allowed bytes (" + maxBytes + ")"
                );
            }
            for (Throwable t = ex; t != null; t = t.getCause()) {
                if (t instanceof DomainException de) {
                    throw de;
                }
            }
            throw new DomainException(ErrorCode.EXTERNAL_SOURCE_ERROR, "External HTTP transport error", ex);
        }
    }

    private HttpResponse.BodySubscriber<byte[]> rejectedSubscriber(int maxBytes) {
        DomainException tooLarge = new DomainException(
                ErrorCode.UNPROCESSABLE_ENTITY,
                "External response exceeded maximum allowed bytes (" + maxBytes + ")"
        );
        return new HttpResponse.BodySubscriber<>() {
            @Override public CompletionStage<byte[]> getBody() { return CompletableFuture.failedFuture(tooLarge); }
            @Override public void onSubscribe(Flow.Subscription s) { s.cancel(); }
            @Override public void onNext(List<ByteBuffer> item) {}
            @Override public void onError(Throwable throwable) {}
            @Override public void onComplete() {}
        };
    }

    private URI resolveRedirectUri(URI current, String location) {
        URI parsed = SsrfUrlPolicy.parseStrictUri(location);
        return parsed.isAbsolute() ? parsed : current.resolve(parsed);
    }

    private boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private static final class BoundedByteSubscriber implements HttpResponse.BodySubscriber<byte[]> {
        private final int maxBytes;
        private final AtomicBoolean tooLarge;
        private final CompletableFuture<byte[]> future = new CompletableFuture<>();
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        private long received;
        private boolean failed;

        BoundedByteSubscriber(int maxBytes, AtomicBoolean tooLarge) {
            this.maxBytes = maxBytes;
            this.tooLarge = tooLarge;
        }

        @Override public CompletionStage<byte[]> getBody() { return future; }
        @Override public void onSubscribe(Flow.Subscription subscription) { this.subscription = subscription; subscription.request(Long.MAX_VALUE); }

        @Override
        public void onNext(List<ByteBuffer> items) {
            if (failed) {
                return;
            }
            for (ByteBuffer buf : items) {
                int len = buf.remaining();
                received += len;
                if (received > maxBytes) {
                    failed = true;
                    tooLarge.set(true);
                    subscription.cancel();
                    future.completeExceptionally(new DomainException(
                            ErrorCode.UNPROCESSABLE_ENTITY,
                            "External response exceeded maximum allowed bytes (" + maxBytes + ")"
                    ));
                    return;
                }
                byte[] chunk = new byte[len];
                buf.get(chunk);
                out.write(chunk, 0, len);
            }
        }

        @Override
        public void onError(Throwable throwable) {
            if (!failed) {
                future.completeExceptionally(throwable);
            }
        }

        @Override
        public void onComplete() {
            if (!failed) {
                future.complete(out.toByteArray());
            }
        }
    }
}
