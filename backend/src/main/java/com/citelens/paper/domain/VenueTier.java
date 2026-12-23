/*
 * @citelens-id: CL-PPR-DOM-004
 * @citelens-feature: paper
 * @citelens-layer: domain
 * @citelens-pattern: ValueEnum
 * @citelens-role: 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형
 * @citelens-reqs: FR-101, FR-102
 * @citelens-doc: docs/code-map/modules/paper/CL-PPR-DOM-004.md
 * @citelens-depends-on: none
 */
package com.citelens.paper.domain;

public enum VenueTier {
    TOP_CONF,
    TOP_JOURNAL,
    OTHER_VENUE,
    PREPRINT_ONLY
}
