/*
 * @citelens-id: CL-TRE-AIN-002
 * @citelens-feature: dependencytree
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러
 * @citelens-reqs: FR-301, FR-302, NFR-02
 * @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-AIN-002.md
 * @citelens-depends-on: CL-SHR-DOM-001, CL-TRE-AIN-001, CL-TRE-DOM-006, CL-TRE-PIN-001
 * @citelens-endpoints: GET /api/v1/papers/{paperId}/dependency-tree
 */
package com.citelens.dependencytree.adapter.in.web;

import com.citelens.dependencytree.application.port.in.GetDependencyTreeUseCase;
import com.citelens.dependencytree.domain.TreeDirection;
import com.citelens.shared.domain.PaperId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers/{paperId}/dependency-tree")
public class DependencyTreeController {
    private final GetDependencyTreeUseCase getDependencyTreeUseCase;

    public DependencyTreeController(GetDependencyTreeUseCase getDependencyTreeUseCase) {
        this.getDependencyTreeUseCase = getDependencyTreeUseCase;
    }

    @GetMapping
    public DependencyTreeResponseDto getDependencyTree(
            @PathVariable long paperId,
            @RequestParam(defaultValue = "3") int hops,
            @RequestParam(defaultValue = "30") int maxNodes,
            @RequestParam(defaultValue = "BACKWARD") TreeDirection direction
    ) {
        return DependencyTreeResponseDto.from(
                getDependencyTreeUseCase.execute(new PaperId(paperId), hops, maxNodes, direction)
        );
    }
}
