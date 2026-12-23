/*
 * @citelens-id: CL-TRE-PIN-001
 * @citelens-feature: dependencytree
 * @citelens-layer: port-in
 * @citelens-pattern: UseCasePort
 * @citelens-role: 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-PIN-001.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-DOM-004, CL-TRE-DOM-006
 */
package com.citelens.dependencytree.application.port.in;

import com.citelens.dependencytree.domain.DependencyTreeGraph;
import com.citelens.dependencytree.domain.TreeDirection;
import com.citelens.shared.domain.PaperId;

public interface GetDependencyTreeUseCase {
    DependencyTreeGraph execute(PaperId seedPaperId, int hops, int maxNodes, TreeDirection direction);
}
