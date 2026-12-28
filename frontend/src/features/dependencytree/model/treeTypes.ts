/**
 * @citelens-id: CL-TRE-MDL-001
 * @citelens-feature: dependencytree
 * @citelens-layer: model
 * @citelens-pattern: Model
 * @citelens-role: 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의
 * @citelens-reqs: FR-301, FR-302, FR-303, FR-304
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-MDL-001.md
 * @citelens-depends-on: CL-PPR-MDL-001
 */
import type { DocumentType, ReviewStatus, VenueTier } from '@/features/paper/model/paperTypes';

export type TreeEdgeRole = 'PRIMARY' | 'CROSS_LINK';

export type TreeDirection = 'BACKWARD' | 'FORWARD';

export type CitationStance = 'SUPPORTING' | 'CONTRASTING' | 'MENTIONING' | 'UNCLASSIFIED';

export type GraphTruncationReason =
  | 'COMPLETE'
  | 'DEPTH_LIMIT'
  | 'HUB_PRUNED'
  | 'MAX_NODES_CAP'
  | 'CYCLE_REMOVED';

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
  readonly truncationReasons?: readonly GraphTruncationReason[];
  readonly mainPathPaperIds?: readonly number[];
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
  readonly citationStance?: CitationStance;
  readonly citationContexts?: readonly string[];
}

export interface DependencyTreeResponse {
  readonly seedPaperId: number;
  readonly meta: TreeMeta;
  readonly nodes: readonly TreeNode[];
  readonly edges: readonly TreeEdge[];
}

export interface RelatedWorkItem {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueTier: VenueTier;
  readonly reviewStatus: ReviewStatus;
  readonly sharedCitationCount: number;
  readonly citationCount: number;
  readonly fwci: number | null;
}

export interface RelatedWorksResponse {
  readonly seedPaperId: number;
  readonly cacheHit: boolean;
  readonly timedOutFallback: boolean;
  readonly priorWorks: readonly RelatedWorkItem[];
  readonly derivativeWorks: readonly RelatedWorkItem[];
}

export type CitationIntentType = 'METHODOLOGY' | 'RESULT' | 'BACKGROUND' | 'UNKNOWN';

export interface ImpactedPaper {
  readonly paperId: number;
  readonly title: string;
  readonly publishedYear: number;
  readonly venueTier: VenueTier;
  readonly reviewStatus: ReviewStatus;
  readonly hop: number;
  readonly intentType: CitationIntentType;
  readonly citationStance: CitationStance;
  readonly isInfluential: boolean;
  readonly criticalDependency: boolean;
}

export interface RetractionImpactResponse {
  readonly seedPaperId: number;
  readonly seedTitle: string;
  readonly seedReviewStatus: ReviewStatus;
  readonly retractionReason: string | null;
  readonly retractionNoticeDoi: string | null;
  readonly maxHops: number;
  readonly totalImpactedPapers: number;
  readonly criticalMethodOrResultCount: number;
  readonly truncated: boolean;
  readonly countsByHop: Readonly<Record<string, number>>;
  readonly impactedPapers: readonly ImpactedPaper[];
}
