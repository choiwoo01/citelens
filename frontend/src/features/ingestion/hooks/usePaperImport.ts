/**
 * @citelens-id: CL-ING-HOK-001
 * @citelens-feature: ingestion
 * @citelens-layer: hooks
 * @citelens-pattern: CustomHook
 * @citelens-role: 실시간 논문 Import 상태·AbortController·SSRF 오류 안내 관리 훅
 * @citelens-reqs: FR-103, NFR-09
 * @citelens-doc: docs/code-map/modules/ingestion/CL-ING-HOK-001.md
 * @citelens-depends-on: CL-ING-API-001, CL-ING-MDL-001, CL-SHR-API-001
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import { importPaperByIdentifier } from '@/features/ingestion/api/ingestionApi';
import type { PaperImportResponse } from '@/features/ingestion/model/ingestionTypes';
import { ApiError } from '@/shared/api/httpClient';

export function usePaperImport() {
  const [identifier, setIdentifier] = useState('');
  const [generateEmbedding, setGenerateEmbedding] = useState(true);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<PaperImportResponse | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [errorCode, setErrorCode] = useState<string | null>(null);
  const abortRef = useRef<AbortController | null>(null);

  useEffect(() => () => abortRef.current?.abort(), []);

  const submitImport = useCallback(async () => {
    const trimmed = identifier.trim();
    if (!trimmed) {
      setResult(null);
      setErrorCode('INVALID_REQUEST');
      setErrorMessage('DOI, arXiv ID, OpenAlex ID 또는 허용 HTTPS URL을 입력하세요.');
      return;
    }
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;
    setLoading(true);
    setErrorMessage(null);
    setErrorCode(null);
    setResult(null);

    try {
      const res = await importPaperByIdentifier(
        { identifier: trimmed, generateEmbedding },
        controller.signal
      );
      if (!controller.signal.aborted) {
        setResult(res);
      }
    } catch (err: unknown) {
      if (controller.signal.aborted) return;
      if (err instanceof ApiError) {
        setErrorCode(err.problem.errorCode);
        setErrorMessage(err.problem.detail || err.problem.title);
      } else {
        setErrorCode('REQUEST_FAILED');
        setErrorMessage(err instanceof Error ? err.message : '논문 유입 요청에 실패했습니다.');
      }
    } finally {
      if (!controller.signal.aborted) {
        setLoading(false);
      }
    }
  }, [identifier, generateEmbedding]);

  const clearResult = useCallback(() => {
    setResult(null);
    setErrorMessage(null);
    setErrorCode(null);
  }, []);

  return {
    identifier,
    setIdentifier,
    generateEmbedding,
    setGenerateEmbedding,
    loading,
    result,
    errorMessage,
    errorCode,
    submitImport,
    clearResult,
  };
}
