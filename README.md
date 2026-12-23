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
