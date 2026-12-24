#!/usr/bin/env python3
"""Offline unit tests for scripts/etl/extract_openalex_s3.py using DuckDB fixtures."""

from __future__ import annotations

import csv
import gzip
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

REPO_ROOT = Path(__file__).resolve().parents[2]
DUCKDB_BIN = REPO_ROOT / ".venv-etl" / "bin" / "duckdb"
EXTRACTOR = REPO_ROOT / "scripts" / "etl" / "extract_openalex_s3.py"


class OpenAlexEtlPipelineTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory(prefix="citelens_etl_test_")
        self.root = Path(self.tmp.name)
        self.fixture_parquet = self.root / "works_fixture.parquet"
        self.merged_csv = self.root / "merged_ids.csv.gz"
        self.deleted_csv = self.root / "deleted_ids.csv.gz"
        self._build_fixture()

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def _build_fixture(self) -> None:
        sql = f"""
        COPY (
            SELECT
                'https://openalex.org/W100' AS id,
                'https://doi.org/10.48550/arXiv.2305.12345v2' AS doi,
                'Retrieval Grounded Transformers' AS title,
                DATE '2024-05-10' AS publication_date,
                2024 AS publication_year,
                'article' AS type,
                false AS is_paratext,
                false AS is_retracted,
                120 AS cited_by_count,
                3.45::DOUBLE AS fwci,
                {{'min': 90, 'max': 95}} AS cited_by_percentile_year,
                {{'is_oa': true, 'oa_status': 'green', 'any_repository_has_fulltext': true, 'oa_url': 'https://arxiv.org/pdf/2305.12345'}} AS open_access,
                {{'is_oa': true, 'is_published': false, 'is_accepted': false, 'version': 'submittedVersion', 'pdf_url': 'https://arxiv.org/pdf/2305.12345', 'license': 'cc-by', 'license_id': 'cc-by', 'source': {{'display_name': 'arXiv', 'type': 'repository', 'is_in_doaj': false, 'is_core': false}}}} AS primary_location,
                [
                    {{'is_oa': true, 'is_published': true, 'is_accepted': true, 'version': 'publishedVersion', 'pdf_url': 'https://proceedings.neurips.cc/paper.pdf', 'license': 'cc-by', 'license_id': 'cc-by', 'source': {{'display_name': 'NeurIPS', 'type': 'conference', 'is_in_doaj': false, 'is_core': true}}}}
                ] AS locations,
                {{'display_name': 'Natural Language Processing', 'field': {{'display_name': 'Computer Science'}}, 'subfield': {{'display_name': 'Artificial Intelligence'}}}} AS primary_topic,
                [{{'display_name': 'RAG'}}, {{'display_name': 'Transformers'}}] AS topics,
                [{{'author': {{'id': 'https://openalex.org/A1', 'display_name': 'Alice Researcher', 'orcid': 'https://orcid.org/0000-0000-0000-0001'}}, 'is_corresponding': true}}] AS authorships,
                ['https://openalex.org/W200', 'https://openalex.org/WOLD', 'https://openalex.org/WDEL'] AS referenced_works,
                [{{'year': 2024, 'cited_by_count': 40}}, {{'year': 2025, 'cited_by_count': 80}}] AS counts_by_year,
                '{{"We":[0],"propose":[1],"RAG":[2],"at":[3],"https://github.com/org/repo":[4]}}' AS abstract_inverted_index,
                DATE '2026-10-14' AS updated_date
            UNION ALL
            SELECT
                'https://openalex.org/W200',
                'https://doi.org/10.1000/retracted.1',
                'Retracted Clinical Study',
                DATE '2023-02-01',
                2023,
                'article',
                false,
                true,
                15,
                0.80::DOUBLE,
                {{'min': 20, 'max': 30}},
                {{'is_oa': false, 'oa_status': 'closed', 'any_repository_has_fulltext': false, 'oa_url': NULL}},
                {{'is_oa': false, 'is_published': true, 'is_accepted': true, 'version': 'publishedVersion', 'pdf_url': NULL, 'license': NULL, 'license_id': NULL, 'source': {{'display_name': 'Journal of Medicine', 'type': 'journal', 'is_in_doaj': false, 'is_core': false}}}},
                [],
                {{'display_name': 'Clinical Trials', 'field': {{'display_name': 'Medicine'}}, 'subfield': {{'display_name': 'General Medicine'}}}},
                [{{'display_name': 'Clinical'}}],
                [{{'author': {{'id': 'https://openalex.org/A2', 'display_name': 'Bob Medic', 'orcid': NULL}}, 'is_corresponding': false}}],
                [],
                [{{'year': 2024, 'cited_by_count': 10}}],
                NULL,
                DATE '2026-10-14'
            UNION ALL
            SELECT
                'https://openalex.org/WOLD',
                'https://doi.org/10.1000/canon.1',
                'Canonical Merged Foundation Paper',
                DATE '2021-01-01',
                2021,
                'article',
                false,
                false,
                500,
                5.10::DOUBLE,
                {{'min': 98, 'max': 99}},
                {{'is_oa': true, 'oa_status': 'gold', 'any_repository_has_fulltext': true, 'oa_url': 'https://example.org/p.pdf'}},
                {{'is_oa': true, 'is_published': true, 'is_accepted': true, 'version': 'publishedVersion', 'pdf_url': 'https://example.org/p.pdf', 'license': 'cc-by', 'license_id': 'cc-by', 'source': {{'display_name': 'ICML', 'type': 'conference', 'is_in_doaj': false, 'is_core': true}}}},
                [],
                {{'display_name': 'Deep Learning', 'field': {{'display_name': 'Computer Science'}}, 'subfield': {{'display_name': 'Artificial Intelligence'}}}},
                [{{'display_name': 'Optimization'}}],
                [],
                [],
                [],
                NULL,
                DATE '2026-10-14'
            UNION ALL
            SELECT
                'https://openalex.org/WNOISE',
                NULL,
                'Front Matter Cover',
                DATE '2024-01-01',
                2024,
                'paratext',
                true,
                false,
                0,
                NULL::DOUBLE,
                {{'min': NULL::INTEGER, 'max': NULL::INTEGER}},
                {{'is_oa': false, 'oa_status': 'closed', 'any_repository_has_fulltext': false, 'oa_url': NULL}},
                {{'is_oa': false, 'is_published': false, 'is_accepted': false, 'version': NULL, 'pdf_url': NULL, 'license': NULL, 'license_id': NULL, 'source': {{'display_name': 'Noise', 'type': 'journal', 'is_in_doaj': false, 'is_core': false}}}},
                [],
                {{'display_name': 'Noise', 'field': {{'display_name': 'Computer Science'}}, 'subfield': {{'display_name': 'AI'}}}},
                [],
                [],
                [],
                [],
                NULL,
                DATE '2026-10-14'
            UNION ALL
            SELECT
                'https://openalex.org/WDEL',
                NULL,
                'Deleted Work Should Disappear',
                DATE '2022-01-01',
                2022,
                'article',
                false,
                false,
                5,
                0.50::DOUBLE,
                {{'min': 10, 'max': 15}},
                {{'is_oa': false, 'oa_status': 'closed', 'any_repository_has_fulltext': false, 'oa_url': NULL}},
                {{'is_oa': false, 'is_published': true, 'is_accepted': true, 'version': 'publishedVersion', 'pdf_url': NULL, 'license': NULL, 'license_id': NULL, 'source': {{'display_name': 'Some Venue', 'type': 'journal', 'is_in_doaj': false, 'is_core': false}}}},
                [],
                {{'display_name': 'NLP', 'field': {{'display_name': 'Computer Science'}}, 'subfield': {{'display_name': 'AI'}}}},
                [],
                [],
                [],
                [],
                NULL,
                DATE '2026-10-14'
        ) TO '{self.fixture_parquet.as_posix()}' (FORMAT PARQUET);
        """
        res = subprocess.run([str(DUCKDB_BIN), "-c", sql], capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, msg=res.stderr)

        with gzip.open(self.merged_csv, "wt", encoding="utf-8", newline="") as fh:
            w = csv.writer(fh)
            w.writerow(["id", "merge_into_id", "merge_date"])
            w.writerow(["https://openalex.org/WOLD", "https://openalex.org/WCANON", "2026-10-01"])
        with gzip.open(self.deleted_csv, "wt", encoding="utf-8", newline="") as fh:
            w = csv.writer(fh)
            w.writerow(["work_id", "deleted_date"])
            w.writerow(["https://openalex.org/WDEL", "2026-10-02"])

    def test_full_mode_enforces_promotion_retraction_arxiv_demotion_and_reconciliation(self) -> None:
        out_dir = self.root / "out_full"
        res = subprocess.run(
            [
                sys.executable, str(EXTRACTOR),
                "--input-parquet", str(self.fixture_parquet),
                "--merged-ids-csv", str(self.merged_csv),
                "--deleted-ids-csv", str(self.deleted_csv),
                "--output-dir", str(out_dir),
                "--target-papers", "100",
            ],
            capture_output=True, text=True,
        )
        self.assertEqual(res.returncode, 0, msg=res.stderr)

        with (out_dir / "papers.csv").open(encoding="utf-8") as fh:
            papers = {r["openalex_id"]: r for r in csv.DictReader(fh)}
        self.assertEqual(set(papers.keys()), {"W100", "W200", "WCANON"})
        self.assertEqual(papers["W100"]["review_status"], "VERIFIED_HIGH")
        self.assertEqual(papers["W100"]["venue_tier"], "TOP_CONF")
        self.assertEqual(papers["W100"]["has_code"], "true")
        self.assertEqual(papers["W100"]["arxiv_version"], "2")
        self.assertEqual(papers["W200"]["review_status"], "RETRACTED")
        self.assertEqual(papers["W200"]["domain_profile"], "BIOMED_HEALTH")
        self.assertNotIn("WNOISE", papers)
        self.assertNotIn("WDEL", papers)

        with (out_dir / "paper_external_ids.csv").open(encoding="utf-8") as fh:
            ext_rows = list(csv.DictReader(fh))
        w100_ext = {(r["id_type"], r["external_id"]) for r in ext_rows if r["openalex_id"] == "W100"}
        self.assertIn(("ARXIV", "2305.12345"), w100_ext)
        self.assertFalse(any(t == "DOI" for t, _ in w100_ext))

        with (out_dir / "citation_edges.csv").open(encoding="utf-8") as fh:
            edge_rows = list(csv.DictReader(fh))
        targets = {r["cited_openalex_id"] for r in edge_rows if r["citing_openalex_id"] == "W100"}
        self.assertEqual(targets, {"W200", "WCANON"})

    def test_metrics_only_mode_emits_lightweight_schema(self) -> None:
        out_dir = self.root / "out_metrics"
        res = subprocess.run(
            [
                sys.executable, str(EXTRACTOR),
                "--mode", "metrics-only",
                "--input-parquet", str(self.fixture_parquet),
                "--merged-ids-csv", str(self.merged_csv),
                "--deleted-ids-csv", str(self.deleted_csv),
                "--output-dir", str(out_dir),
                "--target-papers", "100",
            ],
            capture_output=True, text=True,
        )
        self.assertEqual(res.returncode, 0, msg=res.stderr)
        with (out_dir / "metrics.csv").open(encoding="utf-8") as fh:
            reader = csv.DictReader(fh)
            self.assertEqual(
                reader.fieldnames,
                ["openalex_id", "citation_count", "fwci", "cited_by_percentile", "openalex_updated_date"],
            )
            rows = {r["openalex_id"]: r for r in reader}
        self.assertEqual(set(rows.keys()), {"W100", "W200", "WCANON"})
        self.assertEqual(rows["W100"]["fwci"], "3.450")

    def test_min_citations_filter_pushed_to_duckdb(self) -> None:
        out_dir = self.root / "out_min_cit"
        res = subprocess.run(
            [
                sys.executable, str(EXTRACTOR),
                "--input-parquet", str(self.fixture_parquet),
                "--merged-ids-csv", str(self.merged_csv),
                "--deleted-ids-csv", str(self.deleted_csv),
                "--min-citations", "50",
                "--output-dir", str(out_dir),
                "--target-papers", "100",
            ],
            capture_output=True, text=True,
        )
        self.assertEqual(res.returncode, 0, msg=res.stderr)
        with (out_dir / "papers.csv").open(encoding="utf-8") as fh:
            papers = {r["openalex_id"]: r for r in csv.DictReader(fh)}
        self.assertEqual(set(papers.keys()), {"W100", "WCANON"})
        self.assertNotIn("W200", papers)


if __name__ == "__main__":
    unittest.main()
