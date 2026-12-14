<p align="center">
  <img width="1024" height="500" alt="동구라미 배너" src="https://github.com/user-attachments/assets/5e9f9dcd-717a-4f33-843b-4a1d985e53b4" />
</p>

<p align="center">
  수원대학교 동아리 지원 플랫폼 <b>동구라미</b>의 Spring Boot 백엔드 서버
</p>

<p align="center">
  <a href="https://status.2jang.dev"><img src="https://img.shields.io/endpoint?url=https%3A%2F%2Fstatus.2jang.dev%2Fapi%2Fbadge%3Fid%3Ddonggurami-api%26label%3Dstatus%26up%3DOnline%26down%3DOffline%26colorUp%3D10b981%26colorDown%3Ddf484a&style=for-the-badge&logo=cloudflare&logoColor=white&labelColor=065f46" alt="status" /></a><br />
  <img src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Spring%20Boot-3.3.1-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 3.3.1" />
  <img src="https://img.shields.io/badge/MySQL-8.0.35-4479A1?logo=mysql&logoColor=white" alt="MySQL 8.0.35" />
  <img src="https://img.shields.io/badge/Redis-7.0.15-DC382D?logo=redis&logoColor=white" alt="Redis 7.0.15" />
  <img src="https://img.shields.io/badge/Gradle-Build-02303A?logo=gradle&logoColor=white" alt="Gradle" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-Blue%2FGreen%20Deploy-2088FF?logo=githubactions&logoColor=white" alt="GitHub Actions" />
</p>

---

## 📢 서비스 상태

> **웹 서비스([donggurami.net](https://donggurami.net))가 현재 운영 중입니다.** iOS/Android 모바일 앱으로 출시된 이력이 있으며, 현재는 웹 중심으로 서비스되고 있습니다.

| 구분 | 링크 |
|---|---|
| 웹 서비스 (운영 중) | https://donggurami.net |
| API 서버 | https://api.donggurami.net |
| 프론트엔드 저장소 (팀원 작업) | 웹(Vue): [USW-Circle-Link/USW-Circle-Link-Web](https://github.com/USW-Circle-Link/USW-Circle-Link-Web) · 앱(Flutter): [USW-Circle-Link/USW-Circle-Link-APP](https://github.com/USW-Circle-Link/USW-Circle-Link-APP) |
| 앱 출시 이력 | [App Store](https://apps.apple.com/kr/app/id6692607046) · [Google Play](https://play.google.com/store/apps/details?id=com.usw.flag.temp.usw_circle_link) |

## 📌 프로젝트 소개

**동구라미**는 수원대학교 학생을 위한 동아리 지원 플랫폼입니다. 이 저장소는 학생의 동아리 탐색·지원, 동아리 회장의 부원·모집 관리, 동아리연합회(관리자)의 동아리·공지 관리를 **단일 Spring Boot 서버**로 제공하는 백엔드입니다.

- **서비스 시작**: 2024.06 · **본인 참여 기간**: 2025.05 ~ 2025.12 (집중 개발 2025.09 ~ 2025.10) · **상태**: 운영 중
- 하나의 서버가 `USER`(학생 앱/웹) / `LEADER`(회장 웹) / `ADMIN`(동아리연합회 웹) **3개 역할의 클라이언트**를 모두 담당합니다.

**특징적인 도메인 설계**

- 지원서 실체는 **구글폼에 위임**하고, 서버는 "지원 사실"만 기록합니다(`WAIT → PASS / FAIL`).
- 합격/불합격 결과는 **FCM 푸시**로 통보하고, 통보 4일 후 지원서를 스케줄러가 자동 삭제합니다.
- 엑셀로 등록된 부원은 **계정 없는 프로필(비회원)** 로 존재하다가, 가입 절차를 거쳐 계정과 연결된 정회원으로 승격됩니다.

## 🙋 내 기여 범위

1기 운영 이후 **2025년 5월에 2기 백엔드 팀장으로 합류(2025.05~2025.12 참여)**해 기존 서버 코드를 파악하고, 모바일 앱 → 웹 전환 시기(2025.09~10 집중 개발)의 서버 유지보수와 신규 기능, 배포를 맡았습니다. 이 기간 main에 PR 50건을 작성하고 총 55건을 머지했습니다. 이 서버의 상당 부분은 1기 팀원들이 만들었으므로, 제가 만든 것과 팀원이 만든 것을 나눠 적습니다.

**제가 만든 것**

| 항목 | 내용 | 근거 |
|---|---|---|
| 동아리의 밤 현장 인증 | 4자리 공용 코드 + 사용자당 1회 + 레이트리밋 인증 API. 저장소를 Redis에서 MySQL로 옮겨 인증 이력을 영구 보존. 행사 당일(2025-10-30) 인증 210건 처리 | PR #584~#596, `02010eb` · 최종 리팩터링 일부는 팀원(#622) |
| 웹 전환용 CORS·쿠키 정비 | 다중 origin 지원, 리프레시 쿠키 SameSite/Secure 프로퍼티화, GET 본문 요청을 POST로 수정, 허용 헤더 정리 | PR #565~#567, #570, #577, #603 |
| 지원서 중복 제출 방지 | 선조회만으로 막지 못하는 동시 제출을 DB 부분 유니크 제약(`uk_aplict_active`)으로 최종 방어하고, 제약 위반을 `ALREADY_APPLIED`로 변환 | PR #612, `0b85fdf` |
| 배포 자가복구 | 배포 중 헬스체크가 실패하면 포트 정리 → 콜드스타트 → 재검사하는 Self-Heal 단계, 상태 파일 폴백, Pinpoint 기동 오류 수정 | PR #588~#590, `022e16f` |
| API 문서 | 팀 프로젝트 당시 springdoc Swagger UI(`/`) + ReDoc(`/docs`), 데모 저장소는 Scalar(`/docs`)로 전환 | PR #597~#604, #623, `1bc4663` |
| 프로필 중복 확인 | 이름·학번·전화번호가 모두 같은 프로필의 등록 여부와 소속 동아리를 알려 주는 조회 API. 로그인 없이 호출하는 API라서, 값 대입을 막는 학번별·전화번호별 레이트리밋(5회/5분)을 추가 | PR #606, `34a2bbf` · 레이트리밋은 참여 기간 이후 이 저장소에만 추가(팀 저장소에는 없음) |

**팀원이 만든 것**: JWT·Spring Security·Redis 리프레시 토큰(RTR), Bucket4j 분산 레이트리밋, 엑셀 일괄 등록·합불 처리·FCM, 블루/그린 배포 파이프라인 원형과 Pinpoint 도입, 예외 처리 체계.

## ✨ 주요 기능

| 역할 | 클라이언트 | 주요 기능 |
|---|---|---|
| 일반 사용자 (USER) | 모바일 앱 · 웹 | 회원가입(학교 메일 인증)·로그인·아이디/비밀번호 찾기·탈퇴, 동아리 탐색·상세 조회, 동아리 지원, 마이페이지(소속 동아리·지원 내역·프로필), FCM 합불 알림, 동밤 이벤트 인증 |
| 동아리 회장 (LEADER) | 웹 | 동아리 기본 정보·소개/모집글·사진(5슬롯) 관리, 모집 OPEN/CLOSE 토글, 지원자 일괄 합불 처리(FCM 푸시)·추가 합격, 부원 목록·일괄 퇴출 관리, 엑셀 명단 내보내기/가져오기 |
| 관리자 (ADMIN) | 웹 (동아리연합회) | 동아리 생성(회장 계정 동시 발급)·삭제, 카테고리 관리, 공지사항 작성·수정·삭제, 동아리방 층별 도면(B1/F1/F2) 관리 |
| 공통 | — | 통합 로그아웃·토큰 재발급(`/integration/**`), 비로그인 공개 조회(동아리 목록·상세, 공지, 층별 도면 등) |

## 📁 프로젝트 구조

도메인 우선 패키지 구조로, 각 도메인이 `api(Controller) → service → repository` + `domain`, `dto` 계층을 갖습니다.

```
src/main/java/com/USWCicrcleLink/server
├── ServerApplication.java   # 진입점 (@EnableScheduling)
├── admin/                   # 관리자(동아리연합회) — 동아리·카테고리·층별 사진·공지 관리
├── aplict/                  # 동아리 지원서 — 제출·합불 상태 관리
├── club/                    # 동아리 본체(club) + 소개·모집글(clubIntro) — 공개 조회 도메인
├── clubLeader/              # 동아리 회장 — 부원·모집·지원자 관리, 엑셀(POI), FCM 발송
├── email/                   # 이메일 인증 토큰·메일 발송 (Naver SMTP)
├── profile/                 # 사용자 프로필 — User와 1:1, 계정 없는 비회원 프로필 허용
├── user/                    # 일반 사용자 — 가입·인증·마이페이지·이벤트 인증
└── global/                  # 공통 — security(JWT)·exception·response·bucket4j·redis·s3File·validation·config·docs
```

## 🛠 기술 스택

| 분류 | 기술 |
|---|---|
| 언어 / 빌드 | Java 17, Gradle |
| 프레임워크 | Spring Boot 3.3.1 (Web, Validation, AOP) |
| DB / ORM | MySQL 8.0.35, Spring Data JPA(Hibernate), p6spy(SQL 로깅) |
| 인메모리 저장소 | Redis 7.0.15 (Lettuce) — 리프레시 토큰 저장소 + 레이트리밋 버킷 전용(캐시 용도 아님) |
| 보안 | Spring Security, JJWT 0.11.5, BCrypt, Jsoup(XSS 새니타이즈) |
| 레이트리밋 | Bucket4j 8.7.0 + bucket4j-redis — AOP 기반 분산 버킷 |
| 스토리지 | AWS S3 — presigned URL 방식 업로드/조회(유효 1시간) |
| 알림 / 메일 | Firebase FCM(HTTP v1), Naver SMTP(JavaMailSender) — `@Async`가 선언돼 있지만 `@EnableAsync`가 없어 **실제로는 요청 스레드에서 동기 발송**됩니다 |
| API 문서화 | springdoc-openapi 2.6.0 (OpenAPI 문서) + Scalar 화면 |
| 기타 | Apache POI(엑셀), Thymeleaf(메일 템플릿·인증 페이지) |
| 인프라 / 운영 | AWS Lightsail, Nginx(블루/그린), Docker Compose, GitHub Actions, Pinpoint 3.0.1(APM) |

## 🏗 아키텍처

<p align="center">
  <img src="docs/images/aws-architecture.png" alt="동구라미 AWS 아키텍처 다이어그램" width="800" />
</p>

> ⚠️ 다이어그램의 **MariaDB** 표기는 **MySQL(8.0.35)** 의 오기입니다.

- **AWS Lightsail 2-인스턴스 구성**: 웹 인스턴스(Nginx + Spring Boot WAS 2개 `8081/8082` + Redis + Pinpoint Agent)와 DB 인스턴스(MySQL)를 분리 운영합니다.
- **블루/그린 무중단 배포**: Nginx가 참조하는 업스트림 설정(`service-url.inc`)을 교체하는 방식으로 활성 WAS를 전환합니다(상세 흐름은 아래 CI/CD 섹션 참조).
- **Redis의 두 가지 역할**: ① 리프레시 토큰 저장소(TTL 7일) ② Bucket4j 분산 레이트리밋 버킷 — 캐시 용도가 아닙니다.
- **이미지 처리**: 서버는 S3 presigned URL만 발급하고, 업로드/조회는 클라이언트가 S3와 직접 통신합니다.

**요청 처리 파이프라인**

```
클라이언트 → Nginx → CORS 필터 → JWT 필터 → 감사 로깅 필터 → 인가
          → Controller(AOP 레이트리밋) → Service(@Transactional) → JPA Repository → MySQL
```

**인증 체계**

| 항목 | 내용 |
|---|---|
| 액세스 토큰 | HS256 JWT, 유효 30분 |
| 리프레시 토큰 | JWT가 아닌 랜덤 UUID를 Redis에 저장(TTL 7일), HttpOnly 쿠키로 전달 |
| 회전 정책 | 재발급 시 RTR(Refresh Token Rotation), 계정당 1개(단일 세션) |
| 역할 판별 | 매 요청 시 UUID로 Admin/Leader/User 계정을 조회 — 권한 변경·탈퇴가 즉시 반영 |

**스케줄러 4종**: 만료 이메일 토큰 정리(매시 정각) / 통보 4일 경과 지원서 삭제·만료 FCM 토큰 정리·만료 임시회원 정리(매일 자정).

인프라 구성·요청 파이프라인·인증 체계의 상세는 [docs/SERVER_ARCHITECTURE.md](docs/SERVER_ARCHITECTURE.md)를 참고하세요.

## 📡 API 개요

| 항목 | 값 |
|---|---|
| 엔드포인트 | REST 총 **82개** |
| 공통 응답 래퍼 | `ApiResponse { message, data }` |
| 에러 코드 | `ExceptionType` 기반 약 103종 (`ErrorResponse`로 일관 응답) |
| 레이트리밋 | 로그인·메일 발송·코드 검증·프로필 중복 확인 등 어뷰징 취약 경로에 5회/5분 (Bucket4j + Redis) |
| API 문서 | Scalar `/docs` (`/` 는 `/docs` 로 이동) |
| 헬스체크 | `GET /health-check` |

전체 엔드포인트의 요청/응답·에러 코드·레이트리밋 상세는 [docs/API_SPEC.md](docs/API_SPEC.md)에 정리되어 있습니다.

## 🗄 DB 스키마 개요

| 항목 | 값 |
|---|---|
| 테이블 수 | **22개** (JPA 엔티티와 1:1 대응) |
| 영역 구분 | 계정·인증 6 / 동아리 9 / 지원·공지·기타 7 |
| 식별자 설계 | 내부 `bigint` PK + 외부 API용 `binary(16)` UUID(13개 컬럼)의 **이중 식별자** |
| 인증 주체 | USER / LEADER / ADMIN — 물리적으로 분리된 3개 계정 테이블 |

- `uk_aplict_active`: 생성 컬럼으로 조건부 UNIQUE를 에뮬레이션해 "(동아리, 지원자)당 미처리 지원서 1건"을 DB 레벨에서 강제합니다.
- 전체 테이블 명세·ERD·제약조건은 [docs/DB_SCHEMA.md](docs/DB_SCHEMA.md)를 참고하세요.

## 🚀 시작하기

**요구사항**: JDK 17, Docker(Compose)

```bash
git clone https://github.com/2jang/USW-Circle-Link-Server.git
cd USW-Circle-Link-Server

# 1. 로컬 인프라 기동 — MySQL 8.0.35 + Redis 7.0.15
docker-compose up -d

# 2. 빌드
./gradlew build
```

> `docker-compose.yml`은 `TEST_MYSQL_*` 계열 환경변수를 참조하며, 값은 저장소 루트의 `.env` 파일로 주입합니다. 시크릿 값은 README·문서에 기재하지 않습니다.

**프로파일 구성** — `application.yml`이 `src/main/resources/yaml/` 하위 6개 파일을 임포트하며, 기본 활성 프로파일은 `local`입니다.

| 파일 | 용도 |
|---|---|
| `application-local.yml` | 로컬 개발 프로파일 (기본값) |
| `application-prod.yml` | 운영 프로파일 |
| `application-test.yml` | 테스트 프로파일 |
| `application-secret.yml` | 민감 설정 프로파일 — 파일에는 `${JWT_SECRET_KEY}` 같은 환경변수 플레이스홀더만 있으며(실값 없음), 실값은 `.env`/환경변수로 주입 |
| `application-file.yml` | 파일(업로드) 관련 설정 |
| `application-security.yml` | 보안 경로 설정(허용 경로·감사 로깅 대상) |

`local` / `prod` / `test` 각 그룹이 `secret` + `file` + `security`를 공통으로 로드합니다.

> 동아리의 밤 이벤트 인증 코드는 `EVENT_CODE` 환경변수(`event.code`)로만 주입합니다. 코드에 기본값이 없으며, 설정하지 않으면 서버는 정상 기동하지만 모든 이벤트 인증 요청을 거절합니다.

## ⚙️ CI/CD · 배포

`main` 브랜치 대상 PR이 머지되면 GitHub Actions가 AWS Lightsail에 **블루/그린 무중단 배포**를 수행합니다.

```mermaid
flowchart LR
    A["main 대상 PR 머지"] --> B["GitHub Actions<br/>JDK 17 빌드 + .env 생성"]
    B --> C["deploy.zip 전송<br/>SSH/SCP → Lightsail"]
    C --> D["run_new_was.sh<br/>유휴 포트로 신규 WAS 기동"]
    D --> E{"health.sh<br/>/health-check 검사"}
    E -- "200 OK" --> F["switch.sh<br/>Nginx 업스트림 교체 + reload"]
    E -- "실패" --> G["Self-Heal<br/>포트 정리 후 재기동·재검사"]
    F --> H["구 WAS 종료<br/>전환 완료"]
```

| 단계 | 스크립트 | 동작 |
|---|---|---|
| 신규 기동 | `scripts/run_new_was.sh` | 현재 활성 포트(8081/8082)의 반대 포트로 신규 WAS 기동 (prod 프로파일, Pinpoint agent 부착) |
| 헬스체크 | `scripts/health.sh` | 신규 WAS의 `/health-check`를 10초 간격 최대 10회 확인 |
| 전환 | `scripts/switch.sh` | Nginx `service-url.inc`를 신규 포트로 덮어쓰고 reload 후 구 WAS 종료 |

헬스체크가 끝내 실패하면 워크플로의 Self-Heal 단계가 양쪽 포트를 정리하고 재기동·재검사를 시도합니다.

## 🧪 테스트

```bash
./gradlew test
```

통합 테스트는 Testcontainers로 MySQL 8.0.35 컨테이너를 띄우므로 **Docker가 실행 중이어야** 합니다. 배포 워크플로의 `./gradlew build`도 이 테스트를 실행하므로, 테스트가 실패하면 배포되지 않습니다.

**실제로 실행되는 테스트: 18개**

| 테스트 | 종류 | 검증 내용 |
|---|---|---|
| `aplict/service/AplictConcurrentSubmitTest` (3개) | 통합 (Testcontainers MySQL) | 같은 사용자의 동시 제출 20건 → **1건 성공, 19건 `ALREADY_APPLIED`** / 처리 완료된 지원서는 제약에서 빠져 재지원 가능 / DB 제약 단독으로 미처리 지원서 2번째 INSERT 거부 |
| `user/service/EventVerificationServiceTest` (8개) | 단위 (Mockito) | 정상 인증과 가입 순 첫 동아리 기준 저장, 중복 인증, 틀린 코드, 코드 미설정 시 전부 거절, 동시 요청의 유니크 제약 위반 변환, 프로필·동아리 없음, 상태 조회 |
| `profile/service/ProfileDuplicationCheckLimiterTest` (5개) | 단위 (Mockito + 메모리 Bucket4j 버킷) | 요청 한 건이 학번·전화번호 버킷에서 토큰을 하나씩 소비 / 같은 학번에 전화번호를 바꿔 가며 확인하면 6번째부터 거절 / 같은 전화번호에 학번을 바꿔도 6번째부터 거절 / 다른 학번·전화번호는 영향 없음 / 한쪽이 초과돼도 다른 쪽 토큰은 소비 |
| `profile/api/ProfileDuplicationCheckApiTest` (2개) | 단위 (Mockito) | 요청 횟수 확인을 조회보다 먼저 실행 / 초과하면 프로필을 조회하지 않고 거절 |

- 지원서 테이블은 엔티티에 운영 DDL과 같은 `active_flag` 생성 컬럼과 `uk_aplict_active(club_id, profile_id, active_flag)`를 선언해, 로컬·테스트 스키마도 운영과 같은 규칙으로 만들어집니다.
- **그 외 기존 테스트 12개 파일(`admin` · `aplict` · `club` · `profile`)은 전부 주석 처리된 상태**이며 실행되지 않습니다. 2024-08 Spring Security 도입 이후 깨진 채로 주석 처리되었고, `user` · `clubLeader` · `email` 도메인은 테스트가 없습니다. 커버리지는 여전히 제한적입니다.

## 📚 문서

| 문서 | 내용 |
|---|---|
| [docs/API_SPEC.md](docs/API_SPEC.md) | REST 엔드포인트 82개 전수 명세 — 요청/응답, 에러 코드, 레이트리밋 정책 |
| [docs/SERVER_ARCHITECTURE.md](docs/SERVER_ARCHITECTURE.md) | 인프라·배포 구조·요청 파이프라인·인증 체계 상세 |
| [docs/DB_SCHEMA.md](docs/DB_SCHEMA.md) | 22개 테이블 전수 명세 — ERD, 제약조건·인덱스, 설계 관찰 |

## 👥 기여자

커밋 이력 기준 주요 기여자입니다. (전체 목록: [Contributors](https://github.com/2jang/USW-Circle-Link-Server/graphs/contributors))

`hanjh` · `Hyeok` · `gioJioh` · `namgoong` · `2jang` · `Hyeonwoo Cho` · `HOYA`
