/*
 * @citelens-id: CL-ING-AIN-005
 * @citelens-feature: ingestion
 * @citelens-layer: adapter-in
 * @citelens-pattern: RestController
 * @citelens-role: 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import REST 컨트롤러(201/200)
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-AIN-005.md
 * @citelens-depends-on: CL-ING-AIN-004, CL-ING-DOM-006, CL-ING-PIN-003
 * @citelens-endpoints: POST /api/v1/papers/import
 */
package com.citelens.ingestion.adapter.in.web;

import com.citelens.ingestion.application.port.in.ImportPaperByIdentifierUseCase;
import com.citelens.ingestion.domain.ImportedPaperSummary;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/papers")
public class PaperImportController {
    private final ImportPaperByIdentifierUseCase importUseCase;

    public PaperImportController(ImportPaperByIdentifierUseCase importUseCase) {
        this.importUseCase = importUseCase;
    }

    @PostMapping("/import")
    public ResponseEntity<PaperImportResponseDto> importPaper(
            @RequestBody(required = false) PaperImportRequestDto request
    ) {
        String identifier = request != null ? request.identifier() : null;
        boolean generateEmbedding = request == null || !Boolean.FALSE.equals(request.generateEmbedding());
        ImportedPaperSummary summary = importUseCase.execute(
                new ImportPaperByIdentifierUseCase.Command(identifier, generateEmbedding)
        );
        HttpStatus status = summary.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(PaperImportResponseDto.from(summary));
    }

    public record PaperImportRequestDto(String identifier, Boolean generateEmbedding) {}
}
