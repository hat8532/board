# AI 사용 기록

> ⚠ 이 기록은 **사실대로** 남기는 문서입니다. **본인이 기억하는 것과 다르면 고쳐 쓰세요.** 특히 "본인이 한 일" 열은 본인이 확인하고 확정해야 합니다.

사용한 AI: Claude (Anthropic) — Claude Code

## 1. 참고한 자료

- MyBatis 공식 문서: Mapper XML(`select`, `insert`, `useGeneratedKeys`), DOCTYPE
- MariaDB 문서: `WITH RECURSIVE`(재귀 CTE), `LIMIT/OFFSET`, `LPAD`, `CONCAT`, `DATE_FORMAT`
- Spring Boot/MVC 문서: `ResponseStatusException`, `@RequestParam`, `@PathVariable`, `@RequestBody`
- Vue 3 문서: `ref`, `v-for`, `v-if`, `v-model`, 컴포넌트 `props`/`emit`, `computed`, `watch`
- 과거 개인 프로젝트의 페이징 클래스(개념만 참고, 이번 규칙과 달라 코드는 가져오지 않음)

## 2. AI를 활용한 부분

### 2-1. 설명·힌트를 받고 본인이 코드를 작성한 부분

| 부분 | AI가 한 일 | 본인이 한 일 |
|---|---|---|
| 데이터 설계 | 자기 참조 FK, `DEFAULT` 설명 | ERD 작성, `CREATE TABLE`, 초기 데이터 10건 `INSERT`를 직접 작성하고 오류를 고침 |
| 재귀 쿼리(깊이까지) | 재귀 CTE 개념, 시작/반복 부분, JOIN 조건에 대한 설명과 힌트, 작성한 쿼리의 오류 지적 | `WITH RECURSIVE`를 DBeaver에서 단계별로 직접 작성 |
| 재귀 쿼리(정렬 `path`) | 정렬 방식 설계(작성일 + 글번호를 고정 길이로 이어 붙이는 경로), 단계별 안내, 시작 부분의 `CAST(... AS CHAR(4000))` 한 줄 제시 | 구간 만드는 `SELECT`를 실행해 확인, 반복 부분의 `CONCAT(t.path, '/', ...)`와 `ORDER BY path`를 입력하고 정답표와 비교 |
| Mapper 인터페이스, XML 일부 | 구조·문법 설명, 오류 지적(`List<...>` 선언, `insert` 컬럼 등) | 인터페이스, `select`/`insert` XML, `application.properties`, DTO(Lombok) 작성 |
| Service / Controller | 메서드 뼈대와 빈칸을 제시하고, 틀린 곳을 짚어 줌(예: 없는 글 판단 조건, 부모 확인) | 코드를 직접 입력하고 수정, 실행해서 확인 |
| 설정 (`time_zone`, `include-message`, 프록시) | 필요한 설정과 이유를 알려 줌 | 코드를 직접 입력 |

### 2-2. AI가 직접 작성한 코드

| 파일/부분 | 내용 |
|---|---|
| 프론트엔드 화면 전체 | `api.js`, `App.vue`, `BoardList.vue`, `BoardDetail.vue`, `PostForm.vue`, `style.css` (목록·페이지 이동, 상세·계층 표시, 등록 폼과 검사, 오류 안내). 시작 단계의 목록 화면 일부와 `vite.config.js` 프록시 한 줄은 안내에 따라 본인이 입력 |
| 자동 테스트 전체 | `BackendApplicationTests`(Mapper 7개), `BoardApiTest`(API 25개), 테스트 전용 설정(`src/test/resources`, 별도 DB `board_test`). 기존에 본인이 만든 출력 확인용 테스트는 정답 비교형 테스트로 교체 |
| `db/01_schema.sql`, `02_data.sql` 파일화, `03_tree.sql` | 본인이 만든 스키마·데이터를 스크립트 파일로 정리(인덱스 `idx_board_parent` 추가), 재귀 SQL의 설명 주석 작성 |
| 문서 | README, 풀이 기록, 검증 기록, AI 사용 기록 |
| `.gitignore`, `.gitattributes`, git 저장소 생성 | 제출용 정리 |

## 3. 본인이 검증한 내용

AI가 만든 코드는 아래 방법으로 검증했습니다. (검증 기록.md 참고)

- 재귀 쿼리 결과를 과제 5항 정답표(1번 기준 `1,2,3,4,8,7,5`, 깊이 `0,1,2,3,4,2,1`)와 직접 비교
- 서버 실행 후 브라우저 주소창에서 목록(`10, 6, 1`), 건수, 오류(`page=0`, `page=abc`) 확인
- 테스트로 답글을 등록해 보고 작성일이 UTC로 저장되는 문제를 발견 → 시간대 설정으로 해결
- 자동 테스트 32개 통과, 실제 DB가 테스트에 영향받지 않음을 확인
- 화면(목록, 상세, 답글 등록)을 직접 눌러 본 결과와, 코드를 읽으며 이해한 내용
