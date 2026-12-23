/**
 * @citelens-id: CL-FLT-HOK-001
 * @citelens-feature: filterassist
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 자연어 필터 추천 입력·실행·오류 상태 관리 React 훅
 * @citelens-reqs: FR-201, FR-202, FR-203
 * @citelens-doc: docs/code-map/modules/filterassist/CL-FLT-HOK-001.md
 * @citelens-depends-on: CL-FLT-API-001, CL-FLT-MDL-001, CL-PPR-MDL-001
 */
import { useState } from 'react';
import { previewFilterPresets } from '@/features/filterassist/api/filterAssistApi';
import type { FilterAssistPreviewResponse } from '@/features/filterassist/model/filterAssistTypes';
import type { DomainProfile } from '@/features/paper/model/paperTypes';

export function useFilterAssist() {
  const [question, setQuestion] = useState('');
  const [domainProfile, setDomainProfile] = useState<DomainProfile>('CS_AI');
  const [peerReviewedOnly, setPeerReviewedOnly] = useState(true);
  const [data, setData] = useState<FilterAssistPreviewResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const runPreview = async () => {
    const trimmed = question.trim();
    if (trimmed.length < 2) {
      setErrorMessage('연구 질문을 2자 이상 입력해 주세요.');
      return;
    }
    setLoading(true);
    setErrorMessage(null);
    try {
      const response = await previewFilterPresets({
        question: trimmed,
        domainProfile,
        peerReviewedOnly,
      });
      setData(response);
    } catch (err: unknown) {
      setErrorMessage(err instanceof Error ? err.message : '필터 프리셋 추천 요청에 실패했습니다.');
    } finally {
      setLoading(false);
    }
  };

  return {
    question,
    setQuestion,
    domainProfile,
    setDomainProfile,
    peerReviewedOnly,
    setPeerReviewedOnly,
    data,
    loading,
    errorMessage,
    runPreview,
  };
}
