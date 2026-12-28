package com.citelens.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SsrfUrlPolicyUnitTest {

    private static final SsrfUrlPolicy.DnsResolver PUBLIC_DNS =
            host -> new InetAddress[]{InetAddress.getByName("93.184.216.34")};

    @ParameterizedTest
    @ValueSource(strings = {
            "https://doi.org/10.1145/3292500.3330919",
            "https://dx.doi.org/10.1038/s41586-021-03819-2",
            "https://arxiv.org/abs/1706.03762",
            "https://arxiv.org/pdf/2005.11401.pdf",
            "https://export.arxiv.org/api/query?id_list=1706.03762",
            "https://api.openalex.org/works/W2741809807",
            "https://api.semanticscholar.org/graph/v1/paper/batch",
            "https://www.ebi.ac.uk/europepmc/webservices/rest/search"
    })
    void allowsAllowlistedHttpsAcademicUrlsWithPublicDns(String url) {
        URI uri = SsrfUrlPolicy.validateExternalHttpsUri(url, PUBLIC_DNS);
        assertThat(uri.getScheme()).isEqualTo("https");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://doi.org/10.1000/xyz",
            "file:///etc/passwd",
            "gopher://127.0.0.1:6379/_INFO",
            "ftp://doi.org/file",
            "data:text/html,<script>alert(1)</script>",
            "javascript:alert(1)",
            "https://user:pass@doi.org/10.1000/xyz",
            "https://doi.org:8443/10.1000/xyz",
            "https://doi.org.evil.com/10.1000/xyz",
            "https://evil.com/10.1000/xyz",
            "https://doi.org./10.1000/xyz",
            "https://127.0.0.1/latest/meta-data",
            "https://169.254.169.254/latest/meta-data",
            "https://2130706433/secret",
            "https://0x7f000001/secret",
            "https://[::1]/secret",
            "https://[::ffff:169.254.169.254]/latest/meta-data",
            "https://doi.org\\@evil.com/10.1000/xyz",
            "https://doi.org/10.1000/\nxyz"
    })
    void blocksForbiddenSchemesPortsHostsIpLiteralsAndControlChars(String rawUrl) {
        assertThatThrownBy(() -> SsrfUrlPolicy.validateExternalHttpsUri(rawUrl, PUBLIC_DNS))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0.0.0.0",
            "10.0.0.1",
            "100.64.0.1",
            "127.0.0.1",
            "169.254.169.254",
            "172.16.0.1",
            "192.168.1.1",
            "192.0.2.1",
            "198.18.0.1",
            "240.0.0.1",
            "::1",
            "fc00::1",
            "fd12:3456::1",
            "fe80::1",
            "::ffff:127.0.0.1",
            "::ffff:169.254.169.254",
            "::ffff:10.0.0.5",
            "::169.254.169.254",
            "::127.0.0.1",
            "64:ff9b::169.254.169.254",
            "64:ff9b:1::1",
            "2002:a9fe:a9fe::",
            "2001:0000::1",
            "2001:db8::1",
            "100::1",
            "::ffff:0:127.0.0.1"
    })
    void blocksPrivateLoopbackLinkLocalMetadataAndMappedIpv6DnsResolutionsWithoutLeakingIp(String ip) {
        SsrfUrlPolicy.DnsResolver rebindingDns = host -> new InetAddress[]{InetAddress.getByName(ip)};
        assertThatThrownBy(() -> SsrfUrlPolicy.validateExternalHttpsUri("https://doi.org/10.1000/xyz", rebindingDns))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    assertThat(((DomainException) ex).errorCode()).isEqualTo(ErrorCode.SSRF_BLOCKED);
                    assertThat(ex.getMessage()).doesNotContain(ip);
                });
    }

    @Test
    void blocksDnsFailureAndEmptyResultsAndSanitizesDisplayUrls() {
        SsrfUrlPolicy.DnsResolver failingDns = host -> {
            throw new UnknownHostException(host);
        };
        assertThatThrownBy(() -> SsrfUrlPolicy.validateExternalHttpsUri("https://doi.org/10.1000/xyz", failingDns))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> SsrfUrlPolicy.validateExternalHttpsUri("https://doi.org/10.1000/xyz", h -> new InetAddress[0]))
                .isInstanceOf(DomainException.class);

        assertThat(SsrfUrlPolicy.sanitizeDisplayHttpUrl("https://arxiv.org/pdf/1706.03762.pdf")).isNotNull();
        assertThat(SsrfUrlPolicy.sanitizeDisplayHttpUrl("javascript:alert(1)")).isNull();
        assertThat(SsrfUrlPolicy.sanitizeDisplayHttpUrl("https://user:pass@example.com/a.pdf")).isNull();
        assertThat(SsrfUrlPolicy.sanitizeDisplayHttpUrl("https://example.com\\bad")).isNull();
    }
}
