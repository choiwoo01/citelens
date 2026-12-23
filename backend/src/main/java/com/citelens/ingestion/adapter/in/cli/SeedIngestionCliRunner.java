/*
 * @citelens-id: CL-ING-AIN-003
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-in
 * @citelens-pattern: CliRunner
 * @citelens-role: --citelens.cli.ingest-seed=true 단발 CLI 시드 적재 ApplicationRunner
 * @citelens-reqs: FR-102, FR-501
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AIN-003.md
 * @citelens-depends-on: CL-ING-DOM-001, CL-ING-DOM-003, CL-ING-PIN-001
 */
package com.citelens.ingestion.adapter.in.cli;

import com.citelens.ingestion.application.port.in.IngestSeedCorpusUseCase;
import com.citelens.ingestion.domain.IngestionSummary;
import com.citelens.ingestion.domain.SeedCatalog;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "citelens.cli", name = "ingest-seed", havingValue = "true")
public class SeedIngestionCliRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedIngestionCliRunner.class);

    private final IngestSeedCorpusUseCase ingestSeedCorpusUseCase;
    private final SeedCatalog seedCatalog;

    public SeedIngestionCliRunner(
            IngestSeedCorpusUseCase ingestSeedCorpusUseCase,
            SeedCatalog seedCatalog
    ) {
        this.ingestSeedCorpusUseCase = ingestSeedCorpusUseCase;
        this.seedCatalog = seedCatalog;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> domains = parseDomains(args);
        int limit = parseIntOption(args, "citelens.cli.seed-limit", SeedCatalog.MAX_SEED_LIMIT);
        int maxHops = parseIntOption(args, "citelens.cli.seed-hops", 1);
        int maxRefs = parseIntOption(args, "citelens.cli.seed-max-refs", 10);

        SeedCatalog.ResolvedSeeds resolved = seedCatalog.resolve(domains, limit);
        IngestionSummary summary = ingestSeedCorpusUseCase.execute(
                new IngestSeedCorpusUseCase.Command(resolved.arxivIds(), maxHops, maxRefs)
        );
        log.info(
                "[SeedIngestionCliRunner] domains={} seeds={} processed={} upserted={} edges={} elapsedMs={}",
                resolved.domainsUsed(),
                resolved.arxivIds().size(),
                summary.papersProcessed(),
                summary.papersUpserted(),
                summary.edgesUpserted(),
                summary.elapsedMillis()
        );
    }

    private List<String> parseDomains(ApplicationArguments args) {
        List<String> values = args.getOptionValues("citelens.cli.seed-domains");
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .flatMap(v -> Arrays.stream(v.split(",")))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private int parseIntOption(ApplicationArguments args, String name, int defaultValue) {
        List<String> values = args.getOptionValues(name);
        if (values == null || values.isEmpty() || values.get(0).isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(values.get(0).trim());
    }
}
