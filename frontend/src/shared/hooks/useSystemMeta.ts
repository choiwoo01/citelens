/**
 * @citelens-id: CL-SHR-HOK-001
 * @citelens-feature: shared
 * @citelens-layer: hooks
 * @citelens-pattern: DataHook
 * @citelens-role: 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅
 * @citelens-reqs: NFR-06
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-HOK-001.md
 * @citelens-depends-on: CL-SHR-API-001, CL-SHR-MDL-001
 */
import { useEffect, useState } from 'react';
import { fetchSystemMeta } from '@/shared/api/httpClient';
import type { SystemMeta } from '@/shared/model/problemDetail';

export interface SystemMetaState {
  readonly data: SystemMeta | null;
  readonly loading: boolean;
  readonly errorMessage: string | null;
}

export function useSystemMeta(): SystemMetaState {
  const [state, setState] = useState<SystemMetaState>({
    data: null,
    loading: true,
    errorMessage: null,
  });

  useEffect(() => {
    const controller = new AbortController();
    fetchSystemMeta(controller.signal)
      .then((meta) => {
        setState({ data: meta, loading: false, errorMessage: null });
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        const message = err instanceof Error ? err.message : 'Unable to reach API';
        setState({ data: null, loading: false, errorMessage: message });
      });
    return () => controller.abort();
  }, []);

  return state;
}
