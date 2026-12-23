---
feature: shared
code: SHR
reqs: [SHARED, INFRA, NFR-03, NFR-05, NFR-06]
db_tables: []
---

# Feature: `shared` Bounded Context (Shared Kernel)

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 모든 Feature가 공통으로 참조하는 초소형 공유 커널(비즈니스 로직 금지), Spring Boot 애플리케이션 부트스트랩, `Clock` 빈, 런타임 외부 설정 바인딩, RFC 7807 전역 예외 변환, 시스템 메타 엔드포인트를 소유한다.

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- `PaperId` (`record`), `ErrorCode` (`enum`), `DomainException`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- 없음 (공유 커널 및 인프라 부트스트랩 전용)

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature는 `shared.domain.*`의 공통 타입만 참조하며, 비즈니스 규칙을 `shared`로 올리지 않는다.

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** 없음
- **REST Endpoints:** `GET /api/v1/system/meta`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `SHARED` / `INFRA` / `NFR-06` | `v1.0` 스캐폴딩 완료 | `CL-SHR-DOM-001~003`, `CL-SHR-CFG-001~003`, `CL-SHR-AIN-001~003`, `CL-SHR-MDL-001`, `CL-SHR-API-001`, `CL-SHR-HOK-001`, `CL-SHR-CMP-001`, `CL-SHR-CFG-004` |
