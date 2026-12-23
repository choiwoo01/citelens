---
feature: <feature>
code: <FEAT>
reqs: [FR-xxx, NFR-xx]
db_tables: []
---

# Feature: `<feature>` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 이 Feature가 책임지는 핵심 비즈니스 영역과 제외 범위

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- 주요 엔티티, 값 객체(`record`), 상태 머신, 정책 인터페이스 목록

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** 외부(Controller/타 Feature)에 노출하는 유스케이스 계약
- **Outbound Ports (`port-out`):** 영속성/캐시/외부 API/Clock 의존성 인터페이스

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** (해당 시 기재)
- **REST Endpoints:** (해당 시 기재)

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-xxx` | 설계 / 구현 중 / 완료 | `CL-FEAT-...` |
