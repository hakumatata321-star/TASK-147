# Test Coverage Audit

## Project Type Detection
- Declared in README title as Android app: `repo/README.md:1`.
- Inferred type: **android** (explicit, no fallback).

## Backend Endpoint Inventory
Static inspection found no backend HTTP surface in this repository.

Evidence:
- Single Android module only: `include(":app")` in `repo/settings.gradle.kts:18`.
- No server routing/controller annotations found by static search (`@GET/@POST/@RequestMapping/@RestController`): repository-wide grep returned no matches.
- API-flow tests call use cases directly (not HTTP), e.g. `loginUseCase(...)` in `repo/app/src/test/java/com/eaglepoint/storefront/api/AuthenticationFlowTest.kt:65`, `runIngestionUseCase.runForSource(...)` in `repo/app/src/test/java/com/eaglepoint/storefront/api/IngestionQualityFlowTest.kt:112`.

### Endpoint Inventory (METHOD + PATH)
| Endpoint | Status |
|---|---|
| _None_ | No HTTP endpoints defined |

## API Test Mapping Table
| Endpoint (METHOD + PATH) | Covered | Test Type | Test Files | Evidence |
|---|---|---|---|---|
| _N/A (no endpoints exist)_ | No | Non-HTTP (unit/integration without HTTP) | `repo/app/src/test/java/com/eaglepoint/storefront/api/*.kt` | Use-case invocation pattern, e.g. `backupUseCase(...)` in `repo/app/src/test/java/com/eaglepoint/storefront/api/BackupRestoreFlowTest.kt:56` |

## API Test Classification
1. **True No-Mock HTTP**: 0
2. **HTTP with Mocking**: 0
3. **Non-HTTP (unit/integration without HTTP)**: 6 API-flow test classes

## Mock Detection
Mocks/stubs are present in API-flow tests (therefore not true no-mock API tests):
- `mockk(relaxed = true)` in `repo/app/src/test/java/com/eaglepoint/storefront/api/AuthenticationFlowTest.kt:50`.
- `coEvery { ... }` stubbing in `repo/app/src/test/java/com/eaglepoint/storefront/api/CartCheckoutFlowTest.kt:77`.
- mocked `SessionManager` and role stubs in `repo/app/src/test/java/com/eaglepoint/storefront/api/IngestionQualityFlowTest.kt:68` and `repo/app/src/test/java/com/eaglepoint/storefront/api/IngestionQualityFlowTest.kt:72`.
- mocked dispatcher/repository in `repo/app/src/test/java/com/eaglepoint/storefront/api/NotificationFlowTest.kt:37`.
- mocked backup/re-auth dependencies in `repo/app/src/test/java/com/eaglepoint/storefront/api/BackupRestoreFlowTest.kt:42`.
- mocked article repository/session in `repo/app/src/test/java/com/eaglepoint/storefront/api/ContentCurationFlowTest.kt:35`.

## Coverage Summary
- Total endpoints: **0**
- Endpoints with HTTP tests: **0**
- Endpoints with TRUE no-mock tests: **0**
- HTTP coverage %: **N/A** (no endpoints)
- True API coverage %: **N/A** (no endpoints)

## Unit Test Summary

### Backend Unit Tests
- Total static test-file count: **71** `*Test.kt` files under `repo/app/src/test/java/com/eaglepoint/storefront/**`.
- Substantial unit coverage exists across business and data layers, including:
  - Use cases: `repo/app/src/test/java/com/eaglepoint/storefront/domain/usecase/LoginUseCaseTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/domain/usecase/CheckoutUseCaseTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/domain/usecase/ScheduleIngestionUseCaseTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/domain/usecase/ApplyCouponUseCaseTest.kt`.
  - Repositories: `repo/app/src/test/java/com/eaglepoint/storefront/data/repository/OrderRepositoryTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/data/repository/NotificationRepositoryTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/data/repository/BackupRepositoryTest.kt`.
  - Auth/guard/security: `repo/app/src/test/java/com/eaglepoint/storefront/domain/usecase/RoleGuardTest.kt`, `repo/app/src/test/java/com/eaglepoint/storefront/security/SessionManagerTest.kt`.
- Important backend modules not tested: **none clearly missing by class parity** after update (usecase/repository test coverage is broad by filename match).

### Frontend Unit Tests
- Frontend test files found: `repo/app/src/test/java/com/eaglepoint/storefront/ui/home/ImageLoaderTest.kt`.
- Framework/tools evidenced in build config: JUnit, MockK, Truth, coroutine test in `repo/app/build.gradle.kts:87`.
- Frontend modules covered: `ImageLoader.calculateInSampleSize(...)` and `MAX_CACHE_BYTES` (`repo/app/src/test/java/com/eaglepoint/storefront/ui/home/ImageLoaderTest.kt:16`, `repo/app/src/test/java/com/eaglepoint/storefront/ui/home/ImageLoaderTest.kt:61`).
- Important frontend modules not tested: most activities/viewmodels/adapters under `repo/app/src/main/java/com/eaglepoint/storefront/ui/` (login, home, cart, checkout, backup/restore, notifications, ingestion, audit, quality, receipt, saved, editor flows).

**Frontend unit tests: PRESENT**

### Cross-Layer Observation
- Coverage is heavily business/domain focused and mock-driven.
- UI-layer automated coverage is still thin relative to UI surface.

## API Observability Check
- **Weak** for API transport observability: no test shows HTTP method/path because no HTTP layer exists in-repo.
- Use-case input/output assertions are visible (example: `restoreUseCase("user-1", ...)` and `assertThat(result.isFailure)` in `repo/app/src/test/java/com/eaglepoint/storefront/api/BackupRestoreFlowTest.kt:80` and `repo/app/src/test/java/com/eaglepoint/storefront/api/BackupRestoreFlowTest.kt:82`).

## Tests Check
- Docker-based runner exists and is valid for static checks: `repo/docker-compose.yml:1`, `repo/docker-compose.yml:8`, invoking `repo/run_tests.sh`.
- `repo/run_tests.sh` performs source/test structure verification (static), e.g. inventory and content checks at `repo/run_tests.sh:75` and `repo/run_tests.sh:164`.
- `repo/API_tests/run_api_tests.sh:46` and `repo/unit_tests/run_unit_tests.sh:83` execute `./gradlew test`, which is a **local toolchain dependency path** (flagged per strict rule).

## Test Coverage Score (0-100)
**90/100**

## Score Rationale
- Strong positives: wide unit/use-case/repository test breadth after update (71 test files), many success/failure/permission cases, and strong role/security/business-flow assertions.
- HTTP transport API criteria are **N/A** for this Android-only repository (no backend server/endpoints in scope), so this area is not penalized.
- Remaining deductions are limited to frontend/UI automated depth and mock-heavy API-flow style.

## Key Gaps
- No transport/API endpoint tests possible from current repository architecture.
- API-flow suite is still mock-heavy and not true end-to-end through real app runtime boundaries.
- UI activity/viewmodel coverage remains sparse.

## Confidence & Assumptions
- Confidence: **High** for file-based conclusions.
- Assumptions: evaluation scope is this repository only; no external backend code considered.

### Test Coverage Verdict
**PASS** (strong coverage for in-scope Android architecture; transport/API coverage is not applicable).

---

# README Audit

## High Priority Issues
- None.

## Medium Priority Issues
- Startup section could be stricter about emulator creation/boot commands (it currently assumes a connected emulator/device), though install and launch paths are present.

## Low Priority Issues
- Minor encoding artifact in architecture tree (`repo/README.md:38`).

## Hard Gate Failures
- **None detected.**

## Hard Gate Evaluation Evidence
- Formatting/readability present: structured headings/tables/lists (`repo/README.md:1`).
- Android startup instructions present (`./gradlew assembleDebug`, `./gradlew installDebug`) at `repo/README.md:16` and `repo/README.md:19`.
- Access method present: launcher path + adb command at `repo/README.md:113` and `repo/README.md:121`.
- Verification method present: step-by-step checklist at `repo/README.md:125`.
- Environment rule compliance: no forbidden runtime install commands in README.
- Demo credentials for auth-enabled system present with all roles at `repo/README.md:146`.

## README Verdict
**PASS**

### README Final Verdict
README now meets strict hard-gate requirements with clear startup, access, verification, and credential coverage.
