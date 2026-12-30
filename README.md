# Claosgh (클라오스)

하루에 얼마를 썼는지, 카드 실적을 얼마나 채웠는지, 다음 달에 얼마가 빠져나갈지 함께 확인하는 개인용 가계부입니다.

## 실행하기

Docker Desktop 또는 Docker Engine과 Compose 플러그인이 필요합니다. Docker로 앱까지 실행하면 호스트에 Java나 Gradle을 설치할 필요가 없습니다. 아래 명령은 저장소 루트에서 시작하며, 첫 단계 이후에는 모두 `backend/`에서 실행합니다.

### 1. 로컬 설정 준비

처음 실행할 때만 [환경 변수 예시](backend/.env.example)를 복사합니다. 기존 `.env`가 있으면 그대로 사용합니다.

```powershell
cd backend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

첫 실행에는 비밀번호마다 서로 다른 긴 임의의 영문·숫자 조합을 사용하면 Compose와 Spring이 특수문자를 다르게 해석하는 문제를 피할 수 있습니다. 실제 `.env`는 Git과 Docker 빌드 대상에서 제외됩니다.

### 2. PostgreSQL 시작

```powershell
docker compose up -d --wait
docker compose ps
```

[Compose](backend/docker-compose.yaml)는 PostgreSQL 17만 실행합니다. `postgres`가 `healthy`이면 아래 두 방법 중 하나로 앱을 시작합니다.

### 3. 앱 시작

**Docker로 실행** · [Dockerfile](backend/Dockerfile)이 JDK 21과 Gradle Wrapper로 실행 JAR를 만들고 JRE 21 이미지에서 일반 사용자로 실행합니다.

```sh
docker build -t claosgh-backend:local .
docker run --rm --network claosgh_default --env-file .env -e DB_HOST=postgres -e DB_PORT=5432 -p 127.0.0.1:8080:8080 claosgh-backend:local
```

컨테이너에서는 Compose 네트워크의 서비스 이름 `postgres`와 내부 포트 `5432`로 접속합니다. 호스트의 8080 포트를 이미 쓰고 있다면 `-p 127.0.0.1:8081:8080`으로 바꾸고 브라우저에서 8081 포트를 사용합니다.

**호스트에서 개발** · JDK 21을 설치하고 `JAVA_HOME`을 해당 JDK 경로로 설정한 뒤 Gradle Wrapper를 실행합니다.

```powershell
.\gradlew.bat bootRun
```

## Vercel과 Supabase에 배포하기

### 1. Supabase에 빈 DB 준비

1. 새 프로젝트의 **SQL Editor**에서 기본 역할 `postgres`로 [backend/db/schema.sql](backend/db/schema.sql) 전체를 붙여 넣고 한 번 실행합니다. 기존 가계부 테이블이 있는 DB에는 실행하지 마세요.
2. 업무 테이블 7개와 `spring_session`, `spring_session_attributes`가 생성됩니다. SQL은 로컬 데이터를 복사하지 않습니다. [행 수준 보안(RLS)](https://supabase.com/docs/guides/database/postgres/row-level-security)을 켜고 공개 접근 정책을 두지 않으므로 앱은 테이블 소유자로 JDBC에 접속합니다.
3. Supabase의 **Connect → Session pooler**에서 호스트와 사용자 이름을 확인합니다. 아래 예시는 [Supabase의 Spring Boot 연결 안내](https://supabase.com/docs/guides/getting-started/quickstarts/spring-boot)에 따라 포트 `5432`와 TLS를 사용합니다.

### 2. Vercel에서 저장소 가져오기

[Vercel Services](https://vercel.com/docs/services) 프로젝트 **하나**로 가져옵니다. [가져오기 설정 안내](https://vercel.com/kb/guide/python-backend-on-vercel)에 따라 아래 값을 선택합니다.

| 항목 | 선택할 값 |
| --- | --- |
| Root Directory | `./` (루트에 [vercel.json](vercel.json)이 있는 저장소 전체) |
| Framework Preset | **Services** |
| Build Command, Output Directory, Install Command | 기본값 유지 |

[서비스 라우팅](https://vercel.com/docs/services/routing)은 `/api`와 `/api/...`를 경로 그대로 `backend/Dockerfile` 컨테이너에 전달합니다. 나머지는 `frontend/`의 Vite 빌드가 처리합니다. [SPA 경로 재작성](https://vercel.com/docs/frameworks/frontend/vite#using-vite-to-make-spas)은 프론트엔드 안에서만 적용해 `/login`, `/expenses/1/edit` 등을 새로고침해도 앱이 열립니다.

### 3. Vercel 환경 변수

가져오기 화면의 **Environment Variables**에서 운영용 값은 **Production**에만 등록합니다. Preview도 사용한다면 별도 DB에 같은 SQL을 실행하고 해당 환경의 값을 따로 등록합니다.

| 변수 | 입력값 | 필요한 시점 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | 항상 |
| `PORT` | `8080` | 항상 |
| `DB_URL` | `jdbc:postgresql://<POOLER-HOST>:5432/postgres?sslmode=require` | 항상 |
| `DB_USERNAME` | `postgres.<PROJECT-REF>` | 항상 |
| `DB_PASSWORD` | Supabase 프로젝트의 DB 비밀번호 원문 | 항상 |
| `INITIAL_USER_EMAIL` | 최초 로그인 이메일 | 사용자가 없을 때 |
| `INITIAL_USER_PASSWORD` | 최초 로그인용 비밀번호 (DB 비밀번호와 별개) | 사용자가 없을 때 |
| `INITIAL_USER_NAME` | 최초 사용자 표시 이름 | 사용자가 없을 때 |

- `<POOLER-HOST>`와 `<PROJECT-REF>`는 Connect 화면의 실제 값으로 바꿉니다. 사용자 이름과 비밀번호는 URL에 넣지 않습니다. [Vercel 컨테이너 기본 포트](https://vercel.com/docs/functions/runtimes/container#port-resolution)는 80이므로 앱과 일치하도록 `PORT=8080`을 명시합니다.
- 비밀번호는 민감한 값으로 저장합니다. 프론트엔드는 같은 출처의 `/api`를 호출하므로 `VITE_*` 변수나 Supabase API 키가 필요 없습니다.
- 첫 API 요청으로 백엔드가 시작되면 초기 계정과 기본 카테고리·결제수단이 생성됩니다. 로그인 확인 후 `INITIAL_USER_*` 세 값을 제거해도 기존 계정은 유지됩니다. [환경 변수 변경](https://vercel.com/docs/environment-variables)은 다음 배포부터 적용됩니다.

### 4. 배포 전 로컬 검증

Docker, JDK 21, Node.js와 npm을 준비하고 저장소 루트에서 실행합니다. 인증 통합 테스트는 Testcontainers의 빈 PostgreSQL 17에 같은 SQL을 먼저 적용한 뒤 `prod`로 기동합니다. 프록시가 전달한 HTTPS 인식, Secure 쿠키 발급, 세션 저장·삭제와 Swagger 비활성화를 확인합니다. 로컬 Compose DB는 사용하지 않습니다.

```powershell
cd backend
.\gradlew.bat test
cd ../frontend
npm ci
npm run build
npm run lint
```

운영 환경은 Hibernate가 스키마 일치 여부만 검증하고 Spring Session도 테이블을 생성하지 않습니다. 커넥션 풀은 컨테이너당 최대 3개이며 최소 유휴 연결은 0개입니다. 이후 스키마를 바꿀 때는 기존 DB에 필요한 변경 SQL을 먼저 적용하고, 새 DB용 `schema.sql`도 함께 갱신합니다.
