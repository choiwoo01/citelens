/**
 * @citelens-id: CL-TRE-MDL-001
 * @citelens-feature: dependencytree
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 선행 의존성 트리 DAG 노드·간선·오염 경고 메타 타입 정의
 * @citelens-reqs: FR-301, FR-302
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-MDL-001.md
 * @citelens-depends-on: CL-PPR-MDL-001
 */
import type { DocumentType, ReviewStatus, VenueTier } from '@/features/paper/model/paperTypes';

export type TreeEdgeRole = 'PRIMARY' | 'CROSS_LINK';

export type TreeDirection = 'BACKWARD' | 'FORWARD';

export interface TreeHistoryEntry {
  readonly paperId: number;
  readonly title: string;
}

export interface TreeMeta {
  readonly requestedHops: number;
  readonly maxNodes: number;
  readonly totalNodes: number;
  readonly cycleRemovedCount: number;
  readonly retractedAncestorCount: number;
  readonly concernAncestorCount: number;
  readonly preprintAncestorCount: number;
  readonly partialGraph: boolean;
  readonly cacheHit: boolean;
  readonly direction?: TreeDirection;
}

export interface TreeNode {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueTier: VenueTier;
  readonly reviewStatus: ReviewStatus;
  readonly documentType: DocumentType;
  readonly fwci: number | null;
  readonly depth: number;
  readonly readingOrderRank: number;
  readonly hasCode: boolean;
  readonly influentialCitations: number;
}

export interface TreeEdge {
  readonly citingPaperId: number;
  readonly citedPaperId: number;
  readonly edgeRole: TreeEdgeRole;
  readonly weight: number;
  readonly dependencyReason: string;
  readonly isInfluential: boolean;
}

export interface DependencyTreeResponse {
  readonly seedPaperId: number;
  readonly meta: TreeMeta;
  readonly nodes: readonly TreeNode[];
  readonly edges: readonly TreeEdge[];
}
