# [2026-12-23-04] IDE(JDT) Null Analysis 비활성화 결정

- **작성일:** 2026-12-23
- **세션 ID:** `0a400154-659e-45b2-afda-3256655c1e65`
- **대상 버전 / 마일스톤:** `v1.0` 이후 개발 환경 정비 (IDE 설정)
- **관련 요구사항:** `NFR-06` (개발 환경·거버넌스 일관성)
- **관련 ADR / 벤치마크:** 해당 없음 (IDE 로컬 설정, 빌드·아키텍처 영향 없음)

---

## 1. 작업 목표
- VS Code Java 확장(Eclipse JDT LS)이 띄운 알림 *"Null annotation types have been detected in the project. Do you wish to enable null analysis for this project?"*에 대한 판단과 처리.
- 알림이 반복되지 않도록 프로젝트 공유 설정(`.vscode/settings.json`)에 결정을 고정한다.

## 2. 채팅 Q&A 및 의사결정 로그
1. **[질문] Null 분석을 활성화할 것인가?**
   - **관측:** `backend/src` 전체에서 `org.springframework.lang`, `jakarta.annotation`, `javax.annotation`, `org.jspecify`, `org.eclipse.jdt.annotation`의 `@Nullable`/`@NonNull` import를 검색한 결과 **0건**. 알림은 자체 코드가 아니라 클래스패스의 라이브러리(Spring Framework `@Nullable`, JSpecify 등) 때문에 뜬 것으로 판단.
   - **검토 대안:**
     - (A) 활성화(`automatic`): 라이브러리 어노테이션 기준으로 우리 코드가 검사되어 Spring API 호출부마다 null 경고가 쏟아질 위험. 자체 어노테이션이 없어 실익보다 노이즈가 큼 → **기각**.
     - (B) 비활성화(`disabled`): IDE 노이즈 제거. 빌드·`validate_code_rules.py`·`ArchUnit` 게이트에는 영향 없음 → **채택**.
   - **근거:** CiteLens의 null 안전성은 이미 불변 `record`의 컴팩트 생성자 검증과 `sealed interface` 결과 타입(`Verified | OmittedUnverified` 등)으로 보장된다.
2. **[사용자 결정]** 한국어 설명 확인 후 비활성화 적용 및 기록 요청 → (B) 확정.

## 3. 구현 및 변경 내역
- [`.vscode/settings.json`](../../.vscode/settings.json): `"java.compile.nullAnalysis.mode": "disabled"` 추가 (기존 `java.configuration.updateBuildConfiguration: interactive` 유지).
- 프로덕션 코드·스키마·빌드 설정 변경 없음 → 코드 맵/인덱스 영향 없음.

## 4. 검증 및 수치
- `grep -rhoE "import (org\.springframework\.lang|jakarta\.annotation|javax\.annotation|org\.jspecify...|org\.eclipse\.jdt\.annotation)\..*Null.*;" backend/src` → **0건** (자체 null 어노테이션 미사용 확인).
- `validate_code_rules.py --strict` / `index_codebase.py --check` 재실행으로 드리프트 0건 확인 (아래 대시보드 기록 참조).
- 성능 지표: 해당 없음 (IDE 로컬 설정).

## 5. 다음 작업 (Next Step)
- [ ] 향후 null 안전성을 설계 수준으로 강화할 경우(예: `domain` 패키지에 JSpecify `@NullMarked` + NullAway 빌드 검사) 별도 ADR 작성 후 이 설정을 `automatic`으로 전환.
- [ ] `v1.1` 구현 계획(`/plan`) 수립 계속.
