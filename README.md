# 계층형 질문·답변 게시판

원문에 답글을, 답글에 또 답글을 달 수 있는 게시판입니다. 답글 깊이는 고정하지 않으며, 한 글의 모든 후손을 `WITH RECURSIVE` 한 번으로 조회합니다.

## 1. 실행 환경 (개발·검증에 사용한 버전)

| 구분 | 버전 |
|---|---|
| Java | 21 (Oracle JDK 21.0.11) |
| Spring Boot | 4.1.3 (Gradle 9.9.4) |
| MyBatis Spring Boot Starter | 4.1.0 |
| MariaDB JDBC 드라이버 / Lombok | Spring Boot 관리 버전 (build.gradle 참고) |
| DB | MariaDB 13.1.2 (Docker 이미지 `mariadb:latest`) |
| Node.js / npm | 24.20.0 / 11.19.0 |
| Vue / Vite | 3.5.47 / 8.4.2 |
| 필요 프로그램 | Docker Desktop (DB 실행용), DBeaver 등 DB 도구(선택) |

## 2. 폴더 구조

```
board/
├─ backend/     Spring Boot (Controller, Service, Mapper + XML, DTO, 테스트)
├─ frontend/    Vue 3 + Vite (목록, 상세·계층 화면)
├─ db/          01_schema.sql(테이블), 02_data.sql(초기 데이터 10건), 03_tree.sql(재귀 SQL과 설명)
└─ docs/        풀이 기록, 검증 기록, AI 사용 기록
```

## 3. 설치와 실행

### 3-1. DB 실행 (Docker)

```powershell
docker run -d --name board-mariadb -p 127.0.0.1:3306:3306 -e MARIADB_ROOT_PASSWORD=1234 -e MARIADB_DATABASE=board mariadb:latest
```

> `1234`는 **로컬 연습용 예시 값**이며 실제 비밀번호가 아닙니다. 이 값은 `application.properties`와 같아야 합니다.
> **`-p 127.0.0.1:3306:3306`(내 PC에서만 접속)을 꼭 지키세요.** `-p 3306:3306`처럼 쓰면 DB가 모든 네트워크에 열려, 약한 비밀번호의 DB를 노리는 자동 공격에 테이블이 이름 변경·삭제될 수 있습니다(실제로 개발 중 한 번 겪었습니다).
> 컨테이너를 지우면 데이터도 사라집니다(볼륨 미사용). 아래 SQL로 언제든 다시 만들 수 있습니다.

### 3-2. 테이블과 초기 데이터 만들기

```powershell
docker cp db board-mariadb:/tmp/db
docker exec board-mariadb sh -c "mariadb -uroot -p1234 --default-character-set=utf8mb4 board < /tmp/db/01_schema.sql"
docker exec board-mariadb sh -c "mariadb -uroot -p1234 --default-character-set=utf8mb4 board < /tmp/db/02_data.sql"
```

DBeaver 등으로 `db/01_schema.sql` → `db/02_data.sql` 순서로 실행해도 됩니다. (`01_schema.sql`은 기존 `board` 테이블을 지우고 다시 만듭니다.)

### 3-3. 백엔드 실행 (포트 8080)

```powershell
cd backend
.\gradlew.bat bootRun
```

JDK 21이 설치되어 있고 `JAVA_HOME`이 그 JDK를 가리켜야 Gradle이 실행됩니다. (IntelliJ에서는 `BackendApplication`을 실행해도 됩니다.)

### 3-4. 프론트엔드 실행 (포트 5173)

```powershell
cd frontend
npm install
npm run dev
```

PowerShell에서 `npm`이 "스크립트를 실행할 수 없다"며 막히면 `npm.cmd run dev`로 실행하거나 cmd 터미널을 사용합니다.

브라우저에서 http://localhost:5173 을 엽니다. 화면의 `/api` 요청은 Vite 개발 서버가 백엔드(8080)로 넘겨 주므로 CORS 설정이 필요 없습니다(`frontend/vite.config.js`).

### 3-5. 테스트 실행

테스트는 실제 데이터(`board`)가 아니라 **별도 DB `board_test`**를 사용하고, 테스트마다 `db/01_schema.sql`, `db/02_data.sql`로 초기화합니다. 처음 한 번 DB를 만들어 둡니다.

```powershell
docker exec board-mariadb mariadb -uroot -p1234 -e "CREATE DATABASE IF NOT EXISTS board_test DEFAULT CHARACTER SET utf8mb4;"
cd backend
.\gradlew.bat test
```

## 4. DB 연결 설정 예시

`backend/src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:mariadb://localhost:3306/board?sessionVariables=time_zone='+09:00'
spring.datasource.username=root
# 아래 비밀번호는 로컬 연습용 예시 값입니다.
spring.datasource.password=1234
mybatis.mapper-locations=classpath:mapper/*.xml
mybatis.configuration.map-underscore-to-camel-case=true
# 오류 응답에 message(안내 문구)를 포함한다.
spring.web.error.include-message=always
```

- `time_zone='+09:00'`: DB 컨테이너의 기본 시간대가 UTC라서, 등록일(`CURRENT_TIMESTAMP`)이 한국 시간으로 저장되도록 연결마다 맞춥니다.

## 5. 데이터 설계: 평면 vs 트리

**선택: 평면(한 테이블) + 자기 참조 FK**

```
board( BOARD_NO PK, PARENT_NO FK -> board.BOARD_NO (NULL 이면 원문), TITLE, USERNAME, CONTENT, CREATED_AT )
```

- 원문과 답글이 같은 모양이라 한 테이블에 두고, 답글은 `PARENT_NO`로 부모를 가리킵니다. 깊이 컬럼은 **저장하지 않습니다.** 깊이는 "어느 글에서 시작하느냐"에 따라 달라지는 값이라(1번 기준 8번은 4, 2번 기준 8번은 3) 조회할 때 계산합니다.
- 답글을 달 때 부모 글 번호만 넣으면 되고 다른 행을 고칠 필요가 없습니다. 깊이 제한도 없습니다.
- 트리 구조 전용 방식(경로 열거, 중첩 집합 등)은 조회는 빠르지만 등록할 때 다른 행을 고쳐야 해서, 이번 요구(깊이 고정 안 함, 등록이 잦음)에는 평면이 단순하고 안전하다고 판단했습니다.

### 책임 나누기

| 층 | 하는 일 |
|---|---|
| **SQL** (`BoardMapper.xml`) | 재귀 조회로 후손을 모두 찾고, `depth`와 정렬용 `path`를 계산해 **정렬까지 끝낸 목록**을 준다. 원문 목록의 정렬·페이지 자르기, 건수 |
| **Java** (`BoardService`) | 입력 검증(앞뒤 공백 제거, 길이), 페이지 번호 검사와 offset 계산, "없는 글/없는 부모" 판단, 문제가 있으면 `ResponseStatusException`(상태코드 + 안내 문구)을 던짐 |
| **Vue** | 받은 순서 그대로 `depth × 24px` 들여써서 그리기, 전체 페이지 수(건수 ÷ 10 올림) 계산, 화면 쪽 1차 검증, 등록 후 화면 갱신, 오류·빈 목록 안내 |

### 재귀 SQL 요약 (`db/03_tree.sql`, 실제 쿼리는 `BoardMapper.xml`의 `tree`)

1. 시작 부분: 기준 글 한 건 (`depth = 0`)
2. 반복 부분: 이미 찾은 글을 부모로 가진 글을 `board`에서 찾는다 (`depth = 부모 depth + 1`)
3. `path`: `[작성일 14자리 + 글번호 19자리]` 고정 길이 구간을 `/`로 이어 붙인 문자열. 글자순 정렬 = "부모 → 그 자손 전부 → 다음 형제" 순서이고, 같은 부모의 자식은 작성일 오름차순(같으면 글번호 오름차순)이 된다.
4. 마지막 `SELECT ... ORDER BY path`

주요 파라미터: 기준 글 번호 `boardNo` (`WHERE BOARD_NO = #{boardNo}`).

## 6. API 명세

공통: JSON, 문자 인코딩 UTF-8. 글 번호·등록일은 서버(DB)가 정합니다.

| 기능 | 메서드와 주소 | 성공 | 오류 |
|---|---|---|---|
| F01 원문 목록 | `GET /api/boards?page=1` | 200 (글 배열) | 400 (페이지 1 미만, 정수 아님) |
| F01 원문 전체 건수 | `GET /api/boards/count` | 200 (숫자) | |
| F02 원문 등록 | `POST /api/boards` | 201 (저장된 글) | 400 (입력 검증, JSON 형식) |
| F03 답글 등록 | `POST /api/boards/{boardNo}/replies` | 201 | 400, **404** (없는 부모) |
| F04·F05 하위 조회 | `GET /api/boards/{boardNo}/tree` | 200 (글 배열, 깊이 포함) | **404** (없는 글), 400 (번호 형식) |
| F06 상세 | `GET /api/boards/{boardNo}` | 200 | **404**, 400 (번호 형식) |

목록과 건수를 한 번에 주는 대신 **API를 둘로 나눴습니다.** 화면은 두 요청을 함께 보내고, 전체 페이지 수는 `건수 ÷ 10`을 올림해 계산합니다. (두 요청 사이에 글이 등록되면 건수가 한 번 어긋날 수 있다는 단점이 있지만, 단일 사용자 시연 규모에서는 문제가 없다고 판단했습니다.)

### 요청·응답 예시

**원문 목록** `GET /api/boards?page=1` → 글 배열 (작성일 내림차순, 같으면 글번호 내림차순, 한 페이지 10개)

```json
[
  { "boardNo": 10, "title": "화면 사용 문의", "username": "사용자10", "createdAt": "2026-10-01T09:00:00" },
  { "boardNo": 6,  "title": "비밀번호 변경 문의", "username": "사용자6", "createdAt": "2026-10-01T09:00:00" },
  { "boardNo": 1,  "title": "프로그램 설치 문의", "username": "사용자1", "createdAt": "2026-10-01T09:00:00" }
]
```

**원문 전체 건수** `GET /api/boards/count` → `3`

- 페이지 번호가 1 미만이거나 정수가 아니면 **400**. 마지막 페이지를 넘으면 오류가 아니라 **빈 배열**(200).
- 알려진 한계: 페이지 번호가 약 2억 이상(`int` 범위 안의 매우 큰 값)이면 offset 계산이 넘쳐 500이 납니다. (풀이 기록 4항)

**글(원문/답글) 등록** `POST /api/boards`, `POST /api/boards/4/replies`

```json
{ "title": "제목", "username": "작성자", "content": "내용" }
```

응답 201: 저장된 글 전체 (`boardNo`, `parentNo`, `createdAt` 포함). 요청에 `boardNo`, `parentNo`, `createdAt`을 보내도 무시합니다(원문 등록은 `parentNo`를 항상 비움).

**하위 조회** `GET /api/boards/1/tree` → 화면에 그릴 순서 그대로, `depth`는 기준 글이 0

```json
[
  { "boardNo": 1, "parentNo": null, "title": "프로그램 설치 문의", "depth": 0 },
  { "boardNo": 2, "parentNo": 1,    "title": "설치 안내",         "depth": 1 },
  { "boardNo": 3, "parentNo": 2,    "title": "설치 오류 문의",     "depth": 2 },
  { "boardNo": 4, "parentNo": 3,    "title": "오류 확인 방법",     "depth": 3 },
  { "boardNo": 8, "parentNo": 4,    "title": "확인 결과 공유",     "depth": 4 },
  { "boardNo": 7, "parentNo": 2,    "title": "추가 설치 안내",     "depth": 2 },
  { "boardNo": 5, "parentNo": 1,    "title": "다른 설치 방법",     "depth": 1 }
]
```

(응답에는 `username`, `createdAt`도 포함됩니다. 지면상 생략)

- 답글이 없는 글(예: 10번)은 **자기 자신 한 건(깊이 0)**, 없는 번호(예: 999)는 **404**로 구분됩니다.

### 오류 응답 형식 (모든 오류 공통, Spring 기본 형식)

```json
{
  "timestamp": "2026-12-14T00:00:00.000+00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "제목은 1~100자 사이여야 합니다",
  "path": "/api/boards"
}
```

`message`에 안내 문구가 들어 있습니다. 입력 검증은 제목 → 작성자 → 내용 순서로 확인해서 **처음 틀린 항목 하나**만 알려 줍니다. 화면은 `message`를 그대로 보여 줍니다(숫자 변환 실패 같은 영어 기술 문구는 고정 문구로 바꿔 보여 줌).

| 상태코드 | 언제 |
|---|---|
| 400 | 페이지 번호가 1 미만이거나 정수가 아님, 글 번호가 정수가 아님, 제목·작성자·내용 검증 실패, 요청 본문(JSON)이 없거나 깨짐 |
| 404 | 없는 글 조회·하위 조회, 없는 부모 글에 답글, 없는 주소 |
| 500 | 예상하지 못한 서버 오류 |

### 입력 규칙 (화면과 서버 모두 검증)

- 제목 1~100자, 작성자 1~30자, 내용 1~5000자. **앞뒤 공백을 제거한 뒤** 길이를 검사하고 제거한 값을 저장합니다. 공백만 입력하면 오류입니다.
- 글자 수는 자바 `String.length()` 기준입니다. (이모지처럼 2칸을 쓰는 문자는 2글자로 세어 더 엄격하게 제한되는 쪽입니다.)

## 7. 구현하지 않은 것

로그인·회원가입·권한·파일 첨부·웹 에디터·배포는 과제 범위 밖입니다. 선택 기능(글 수정/삭제, 검색, 조회수, 답글 접기/펼치기)은 구현하지 않았습니다.

## 8. 함께 제출하는 문서

- [풀이 기록](docs/풀이기록.md)
- [검증 기록](docs/검증기록.md)
- [AI 사용 기록](docs/AI사용기록.md)
