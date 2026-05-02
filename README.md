## 프로젝트 개요

- 크리에이터(강사)는 강의를 개설하고 수강 정원, 가격, 기간을 설정합니다.
- 클래스메이트(수강생)는 원하는 강의에 수강 신청을 합니다.
- 정원이 초과되면 신청이 불가합니다.
- 신청 후 결제가 완료되어야 수강 확정됩니다.
- 수강 확정 후 일정 기간 내에는 취소가 가능하며, 이후에는 불가합니다.

## 기술 스택

- Java(21) + Spring Boot(3.5.14)
- JPA
- MySQL(8.0.33)
- Docker(29.4.1)

## 실행 방법

1. env 파일 및 env-test 파일 구성

```yaml
# .env
# DB
LOCAL_HOST=localhost

# Docker 컨테이너 내부의 데이터베이스 hostname 설정
DOCKER_HOST=host.docker.internal

# MySQL
MYSQL_ROOT_PASSWORD=1234
MYSQL_DATABASE=companydb
MYSQL_USER=developer
MYSQL_PASSWORD=developer123
```

```yaml
# .env-test
# DB
LOCAL_HOST=localhost

# Docker 컨테이너 내부의 데이터베이스 hostname 설정
DOCKER_HOST=host.docker.internal

# Mysql
MYSQL_ROOT_PASSWORD=1234
MYSQL_DATABASE=testdb
MYSQL_USER=testuser
MYSQL_PASSWORD=test123
```

2. 터미널에서 해당 명령어 입력

```bash
docker compose -f docker-compose-dev.yml up --build
```

## 요구사항 해석 및 가정

1. **강의 생성 및 권한**
- 강의는 **강사(CREATOR)만 생성 가능**
- 강사는 자신이 생성한 강의에 대해서만 관리 가능

---

2. **강의 상태 관리**

강의 상태는 다음 순서로 변경된다:

```
DRAFT → OPEN → FULL → CLOSED
```

상태 정의

- **DRAFT**: 임시 저장 상태
- **OPEN**: 수강 신청 가능한 상태
- **FULL**: 정원 마감 상태 (대기열 운영)
- **CLOSED**: 신청 및 대기열 모두 종료된 상태

---

3. **강의 상태 변경 규칙**
- 강사는 본인이 생성한 강의 상태만 변경 가능
- 상태 변경은 정의된 순서에 따라 진행
- 수강 신청 및 결제 상황에 따라 자동으로 상태가 변경될 수 있음

---

4. **수강 신청 및 결제 정책**

4.1 수강 신청 구조

- 수강 신청 후 **30분 동안 좌석이 임시 보장됨**
- 30분 이내 결제가 완료되지 않으면 신청은 자동 취소됨

4.2 결제 처리 규칙

- 30분 이내 결제 완료 → **확정(CONFIRMED)**
- 30분 초과 후 결제 시도 → **CANCELLED 처리**
- 취소된 경우 대기열 순번이 자동 상승

---

5. **정원 및 상태 전이 규칙**

5.1 OPEN 상태

- 수강 신청이 가능한 기본 상태
- 신청 + 결제 완료 인원이 증가하면 상태 변화 발생

5.2 FULL 상태 (대기열)

- 정원 도달 시 자동 전환
- 대기열 운영 시작
- 대기열 제한
    
    ```
    max(정원 × 3, 100)
    ```
    
- 최대 대기 인원 제한 존재
- 초과 시 CLOSED로 전환

5.3 CLOSED 상태

- 수강 신청 및 대기열 모두 종료
- 더 이상 신청 불가

---

6. **강의 상태 자동 전이 규칙**

FULL 전환 조건

- (신청 + 결제 완료 인원) ≥ 정원

CLOSED 전환 조건

- 대기열 인원이 max(정원 × 3, 100)을 초과한 경우

OPEN ↔ FULL

- 결제 취소 / 시간 만료로 인해 인원 감소 시 OPEN으로 복귀 가능
- 다시 정원 초과 시 FULL로 전환

---

7. **대기열 정책**
- FULL 상태에서는 대기열 순번 기반으로 관리
- 결제 실패 또는 30분 초과 시:
    - 해당 인원은 CANCELLED 처리
    - 대기열 순번 자동 상승

---

8. **유저 구조 가정**
- 사용자 테이블은 단일 구조
- role 컬럼으로 권한 구분

```
CLASSMATE : 수강생
CREATOR   : 강사
```

## 설계 결정과 이유

1. **단일 User 테이블 + Role 기반 권한 분리**
- **설계**
    - 사용자 테이블을 분리하지 않고 단일 `users` 테이블 사용
    - `role` 컬럼으로 `CLASSMATE`, `CREATOR` 권한 구분
- **이유**
    - 구조 단순화로 초기 개발 속도 향상
    - 인증/인가 로직을 Role 기반으로 통일 가능
    - 확장 시에도 Role 추가로 유연하게 대응 가능

---

2. **강의 상태(State) 기반 설계**
- **설계**
    
    ```
    DRAFT → OPEN → FULL → CLOSED
    ```
    
- **이유**
    - 강의 생명주기를 명확하게 관리하기 위함
    - 상태 기반으로 비즈니스 로직 분리 가능
    - 조건 분기 대신 상태 머신 형태로 확장성 확보

---

3. **수강 신청 + 결제 분리 구조**
- **설계**
    - 수강 신청과 결제를 별도 상태로 관리
        - PENDING
        - CONFIRMED
        - CANCELLED
- **이유**
    - 결제 실패/지연 상황을 유연하게 처리 가능
    - 30분 홀딩 정책 적용 가능
    - 상태 기반 트래킹 용이

---

4. **30분 홀딩 정책**
- **설계**
    - 수강 신청 후 30분 동안 좌석 유지
    - 미결제 시 자동 취소 처리
- **이유**
    - 실시간 결제 시스템 없이도 예약 구조 구현 가능
    - 경쟁 기반 수강 시스템 구현
    - 사용자 경험 개선 (임시 좌석 보장)

---

5. **FULL 상태 + 대기열 구조**
- **설계**
    - 정원 도달 시 FULL 상태 전환
    - 대기열 최대 크기:
        
        ```
        max(정원 × 3, 100)
        ```
        
- **이유**
    - 과도한 신청 제한으로 시스템 안정성 확보
    - 현실적인 경쟁 구조 반영
    - 단순 FIFO 구조보다 확장성 있는 대기열 설계

---

6. DB 기반 상태 관리
- **설계**
    - Redis 대신 RDB 기반 상태/대기열 관리
- **이유**
    - 초기 프로젝트 범위에서 인프라 단순화
    - 데이터 영속성 확보
    - 추가 인프라 없이 구현 가능

---

7. **Scheduler 미사용 설계**
- **설계**
    - 자동 처리 로직 없이 서비스 호출 기반 처리
- **이유**
    - 인프라 복잡도 감소
    - 테스트 및 로컬 개발 용이성 확보
    - 추후 Scheduler 확장 가능 구조 유지

---

8. **DTO 기반 응답 구조**
- **설계**
    - Entity 직접 반환하지 않고 DTO 변환 사용
- **이유**
    - 도메인 노출 방지
    - API 응답 구조 안정성 확보
    - 유지보수성 향상

---

9. **PageResponse 커스텀 구조**
- **설계**
    - Spring Page 대신 자체 PageResponse 사용
- **이유**
    - 응답 포맷 통일
    - 프론트 요구사항에 맞춘 구조 제어 가능
    - 불필요한 Spring 의존성 최소화

## 미구현 / 제약사항

### **미구현**

1. **Scheduler (스케줄러) 미구현**
- 30분 시간 제한 기반 자동 처리 로직은 현재 구현되어 있지 않음
- 예를 들어 다음 기능은 미구현 상태:
    - 30분 초과 미결제 건 자동 취소 처리
    - 대기열 자동 승급 처리
    - 정원 상태(FULL ↔ OPEN) 자동 전환

---

2. **알림(Notification) 기능 미구현**
- 다음 기능은 현재 지원되지 않음:
    - 수강 신청 성공/실패 알림
    - 결제 완료 알림
    - 대기열 진입 및 승급 알림
    - 강의 상태 변경 알림 (OPEN / FULL / CLOSED)

---

3. **결제(Payment) 시스템 미구현**
- 실제 결제 처리 로직은 포함되어 있지 않음
- 현재 시스템은 결제 상태를 다음과 같이 **가정 기반으로 처리**:
    - PENDING → CONFIRMED (성공 가정)
    - PENDING → CANCELLED (시간 초과 또는 실패 가정)

**제약사항**

- PG사 연동 없음
- 결제 검증 없음
- 실제 금액 처리 없음
- 결제 상태는 내부 로직으로만 관리

---

4. **시간 기반 처리의 한계**
- 30분 홀딩 정책은 실제 Scheduler 없이 구현되어 있음
- 따라서 다음과 같은 제약이 존재:
    - 실시간 만료 처리 불가
    - 정확한 자동 취소 보장 불가
    - 사용자 요청 기반 처리에 의존

---

5. **대기열 처리 한계**
- 대기열 승급은 자동 트리거가 아닌 로직 기반 처리
- 동시성 환경에서 race condition 발생 가능성 존재
- Redis 등 분산 큐 미사용

## AI 활용 범위

1. **테스트 코드 작성 지원**
- 단위 테스트 및 통합 테스트 코드 작성 보조
- Mockito 기반 Mock 설계 도움
- 경계값 및 예외 케이스 테스트 시나리오 도출
- 비즈니스 로직 검증을 위한 테스트 구조 설계

---

2. **비즈니스 로직 오류 수정**
- 서비스 로직 내 논리 오류 및 예외 처리 문제 점검
- 상태 전이 로직 (OPEN / FULL / CLOSED) 검증 및 개선
- Null 처리 및 컬렉션 처리 안정성 개선
- 예외 발생 조건 및 메시지 구조 개선

---

3. **기술 질의 및 설계 지원**
- Spring Boot, JPA, Java 관련 기술 질의 해결
- 아키텍처 설계 방향 검토
- DB 설계 및 상태 머신 구조 논의
- 예외 처리 및 트랜잭션 설계 검토

## API 목록 및 예시

1. 강의 등록
    
    POST /v1/classes
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // request body
    {
    		"title": "Spring Boot",
    		"description": "Spring Boot를 사용해서 블로그 만들기",
    		"capacity": 30,
    		"price": 200000,
    		"startDate": "2026-07-02",
    		"finishDate": "2026-08-01"
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": 1
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
2. 강의 상태 변경
    
    PUT /classes/status
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // request body
    {
    		"classId": 1,
    		"status": "OPEN"
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": 1
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
3. 강의 목록 조회
    
    GET /v1/classes?status=OPEN
    
    ```json
    // request header
    {
    	"X-USER-ID": 1
    }
    
    // request param
    status=OPEN
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": {
            "content": [
                {
                    "classId": 1,
                    "title": "Spring Boot",
                    "price": 200000,
                    "capacity": 30,
                    "status": "DRAFT"
                }
            ],
            "page": 0,
            "size": 10,
            "totalElements": 1,
            "totalPages": 1,
            "last": true
        }
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
4. 강의 상세 목록 조회
    
    GET /v1/classes/detail?classId=1
    
    ```json
    // request header
    {
    	"X-USER-ID": 1
    }
    
    // request param
    classId=1
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": {
            "classesId": 1,
            "title": "Spring Boot",
            "description": "Spring Boot를 사용해서 블로그 만들기",
            "price": 200000,
            "capacity": 30,
            "startDate": "2026-07-02",
            "finishDate": "2026-08-01",
            "status": "DRAFT",
            "creatorName": "creator",
            "currentNum": 0
        }
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
5. 수강 신청
    
    POST /v1/enrollments
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // request body
    {
    		"classId": 1
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": 1
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
6. 결제 확정 (결제 확정 처리 부분 미구현)
    
    POST /v1/enrollments/{enrollmentId}/confirm
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": 1
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
7. 수강 취소
    
    POST /v1/enrollments/{enrollmentId}/cancel
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // request body
    {
    		"title": "Spring Boot",
    		"description": "Spring Boot를 사용해서 블로그 만들기",
    		"capacity": 30,
    		"price": 200000,
    		"startDate": "2026-07-02",
    		"finishDate": "2026-08-01"
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": 1
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
8. 유저별 수강 신청 목록 조회
    
    GET /v1/enrollments/my
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": {
            "content": [
                {
                    "enrollmentId": 1,
                    "classTitle": "Spring Boot",
                    "creatorName": "classmate",
                    "status": "CONFIRMED"
                }
            ],
            "page": 0,
            "size": 10,
            "totalElements": 1,
            "totalPages": 1,
            "last": true
        }
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    
9. 강의별 수강생 목록 조회
    
    GET /v1/enrollments/classes
    
    ```json
    // request header
    {
    		"X-USER-ID": 1
    }
    
    // response body
    {
        "success": true,
        "code": "SUCCESS",
        "message": "요청이 성공했습니다.",
        "data": [
            {
                "classId": 1,
                "classTitle": "Spring Boot",
                "classMateList": [
                    {
                        "id": 1,
                        "username": "classmate"
                    }
                ]
            }
        ]
    }
    
    // error case 예시: 존재하지 않는 유저가 요청
    {
        "success": false,
        "code": "AUTH_002",
        "message": "접근 권한이 없습니다.",
        "status": 403,
        "timestamp": "2026-05-02 09:49:21"
    }
    ```
    

## 데이터 모델 설명

```sql
Users
- id (PK)               // 고유값
- email (unique)        // 아이디
- password              // 비밀번호
- username              // 이름
- role (ENUM)           // 역할

Classes
- id (PK)               // 고유값
- user_id (FK)          // 강사
- title                 // 강의명
- description           // 강의 설명
- price                 // 가격
- capacity              // 정원
- start_date            // 시작일
- finish_date           // 종료일
- status (ENUM)         // 강의 상태

Enrollments
- id (PK)               // 고유값
- class_id (FK)         // 신청 강의
- user_id (FK)          // 신청 학생
- status (ENUM)         // 신청 상태
- applied_at            // 신청 시간
- paid_at               // 결제 시간
- cancelled_at          // 취소 시간
```

## 테스트 실행 방법

1. 터미널에 해당 명령어 입력

```bash
# 테스트 실행 및 테스트 끝나면 종료
docker compose -f docker-compose.test.yml up --build --abort-on-container-exit

# 종료 및 볼륨 제거
docker compose -f docker-compose.test.yml down -v
```
