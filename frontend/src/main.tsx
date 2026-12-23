/**
 * @citelens-id: CL-SHR-CFG-004
 * @citelens-feature: shared
 * @citelens-layer: config
 * @citelens-pattern: BootstrapEntry
 * @citelens-role: React 18 애플리케이션 루트 마운트 진입점
 * @citelens-reqs: INFRA
 * @citelens-doc: docs/code-map/modules/shared/CL-SHR-CFG-004.md
 * @citelens-depends-on: CL-SHR-CMP-001
 */
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from '@/App';
import '@/styles/citelens.css';

const rootElement = document.getElementById('root');
if (!rootElement) {
  throw new Error('Root element #root not found');
}

createRoot(rootElement).render(
  <StrictMode>
    <App />
  </StrictMode>
);
