# 채권 백오피스 시스템 (Bond Back-office System)

채권 백오피스 업무를 위한 Spring Boot 기반 백엔드 시스템입니다.

## 프로젝트 개요

### 기술 스택
- **Java 17**
- **Spring Boot 3.3.5**
- **Spring Data JPA + Hibernate**
- **MySQL 8.x / H2 (테스트)**
- **Gradle 8.14.3**
- **TestContainers**
- **SpringDoc OpenAPI 2.3.0 (Swagger/OpenAPI 3.0)**

### 아키텍처
- **도메인 주도 설계 (Domain-Driven Design)**

## 프로젝트 구조

```
src/main/java/com/bank/bondbackoffice/
├── BondBackofficeApplication.java           # Spring Boot 메인 클래스
├── domain/                                  # 도메인 계층
│   ├── entity/                             
│   │   ├── Bond.java                       # 채권 엔티티 
│   │   ├── Portfolio.java                  # 포트폴리오 엔티티
│   │   ├── Transaction.java                # 거래 엔티티
│   │   └── Settlement.java                 # 정산 엔티티
│   ├── service/                            # 도메인 서비스 구현체
│   │   ├── BondDomainService.java          # 채권 도메인 서비스
│   │   ├── TradingDomainService.java       # 거래 도메인 서비스
│   │   ├── SettlementDomainService.java    # 정산 도메인 서비스
│   │   └── impl/                           # 구현체
│   ├── repository/                         # 레포지토리 인터페이스
│   │   ├── BondRepository.java
│   │   ├── PortfolioRepository.java
│   │   ├── TransactionRepository.java
│   │   └── SettlementRepository.java
│   └── exception/                          # 도메인 예외 클래스
│       ├── BondBackofficeException.java
│       ├── InsufficientBalanceException.java
│       ├── InvalidTransactionException.java
│       └── SettlementProcessingException.java
├── application/                            # 애플리케이션 계층
│   ├── usecase/                           # 유스케이스
│   │   ├── BondManagementUseCase.java     # 채권 관리 유스케이스
│   │   ├── TradingUseCase.java            # 거래 유스케이스
│   │   └── impl/                          # 구현체
│   │       ├── BondManagementUseCaseImpl.java
│   │       └── TradingUseCaseImpl.java
│   └── dto/                               # DTO 클래스
│       ├── BondCreateDto.java
│       ├── BondResponseDto.java
│       ├── BondSearchDto.java
│       ├── BondSummaryDto.java
│       ├── BuyOrderDto.java
│       ├── SellOrderDto.java
│       ├── TransactionResponseDto.java
│       └── TradingStatsDto.java
└── infrastructure/                         # 인프라스트럭처 계층
    ├── adapter/                           # 어댑터 구현체
    │   ├── controller/                    # REST API 컨트롤러
    │   │   ├── BondController.java        # 채권 관리 API 
    │   │   └── TradingController.java     # 거래 관리 API
    │   └── repository/                    # JPA Repository 구현체
    │       └── JpaBondRepository.java
    └── config/                           # 설정 클래스
        ├── SwaggerConfig.java            # Swagger 설정
        ├── JpaConfig.java                # JPA Auditing 설정
        ├── WebConfig.java                # 웹 설정
        └── GlobalExceptionHandler.java   # 전역 예외 처리
```

## 기능

### 1. 채권 관리 시스템

#### 비즈니스 로직 
- **ISIN 코드 관리**: 한국 표준 KR로 시작하는 12자리
- **이자 계산**: 연간 이자, 일할 계산, 실제 일수 기준
- **만기 관리**: 만기 여부 확인, 남은 일수 계산
- **신용등급**: 한국신용평가 기준 투자등급 판별
- **채권 분류**: 국채, 회사채, 지방채, 금융채

#### API 스펙
```
POST   /api/v1/bonds                          # 채권 등록
GET    /api/v1/bonds/{bondId}                 # 채권 상세 조회
GET    /api/v1/bonds/isin/{isinCode}          # ISIN 코드로 조회
POST   /api/v1/bonds/search                   # 복합 조건 검색
GET    /api/v1/bonds/issuer/{issuer}          # 발행자별 조회
GET    /api/v1/bonds/investment-grade         # 투자등급 채권
GET    /api/v1/bonds/near-maturity            # 만기 임박 채권
PUT    /api/v1/bonds/{bondId}/credit-rating   # 신용등급 업데이트
GET    /api/v1/bonds/{bondId}/interest        # 이자 계산
POST   /api/v1/bonds/batch/maturity           # 만기 배치 처리
GET    /api/v1/bonds/stats/distribution/issuer # 발행자별 분포
GET    /api/v1/bonds/stats/distribution/type   # 종류별 분포
GET    /api/v1/bonds/stats/average-coupon-rate # 평균 쿠폰율
```

### 2. 거래 관리 시스템

#### 거래 처리 로직
- **매입/매도 주문**: 포트폴리오 기반 거래 처리
- **거래 확인/취소**: 거래 상태 관리
- **매도 가능성 체크**: 보유 수량 검증
- **일일 거래 한도**: 고객별 거래 한도 관리
- **대량 거래 모니터링**: 특정 금액 이상 거래 추적
- **KOFIA 보고**: 금융투자협회 보고 의무 이행

### 3. 포트폴리오 관리 시스템
- 고객별 채권 보유 현황 관리
- 포트폴리오 가치 평가
- 수익률 계산

### 4. 정산 시스템 (Settlement)
- DVP (Delivery vs Payment) 정산
- T+1 정산 처리
- 정산 상태 관리

## 환경 설정

### application.yml (프로파일 설정)
```yaml
# SpringDoc OpenAPI 설정 (로컬 개발용)
springdoc:
  api-docs:
    enabled: true
    path: /v3/api-docs
  swagger-ui:
    enabled: true
    path: /swagger-ui.html
    try-it-out-enabled: true
    operations-sorter: method
    tags-sorter: alpha
    doc-expansion: none
    display-request-duration: true

bond:
  backoffice:
    default-coupon-rate: 0.03              # 기본 쿠폰율 3%
    settlement-days: 1                     # T+1 정산
    interest-calculation-schedule: "0 0 1 * * ?"  # 매월 1일 새벽 1시
    kofia-report-timeout: 15               # KOFIA 보고 타임아웃 15분

spring:
  # 로컬: H2, 운영: MySQL 프로파일 분리
  profiles:
    active: local
  
  # DB
  datasource:
    hikari:
      connection-timeout: 20000
      maximum-pool-size: 10
      minimum-idle: 5
  
  # JPA 
  jpa:
    properties:
      hibernate:
        jdbc:
          batch_size: 20
          order_inserts: true
```

## 실행 가이드

### 1. 로컬 환경 실행 (H2 사용)
```bash
./gradlew bootRun --args='--spring.profiles.active=local'

# H2 콘솔 접속
# http://localhost:8080/h2-console
# JDBC URL: jdbc:h2:mem:testdb
```

### 2. MySQL 환경 실행
```bash
# 1. MySQL 데이터베이스 생성
mysql -u root -p
CREATE DATABASE bond_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 2. 환경변수 설정
export DB_USERNAME=admin  
export DB_PASSWORD=Qhdks1!

# 3. 애플리케이션 실행
./gradlew bootRun
```

### 3. API 문서 확인
```
http://localhost:8080/swagger-ui/index.html
http://localhost:8080/swagger-ui.html (리다이렉트)
http://localhost:8080/v3/api-docs (OpenAPI JSON)
```

## 적용한 비즈니스 로직

**1. 실무 이자 계산 로직**
```java
// 연간 이자 계산
public BigDecimal calculateAnnualInterest(BigDecimal principalAmount)

// 일할 계산 (실제 일수 기준)  
public BigDecimal calculateDailyInterest(BigDecimal principalAmount, int days)

// 사용 예시
Bond bond = bondService.getBond("KR1234567890");
BigDecimal interest = bond.calculateDailyInterest(
    new BigDecimal("1000000"), 90  // 100만원, 90일 보유
);
```

**2. 투자등급 판별**
```java
public boolean isInvestmentGrade() {
    // AAA, AA+, AA, AA-, A+, A, A-, BBB+, BBB, BBB- 자동 판별
    return Arrays.asList("AAA", "AA+", "AA", "AA-", "A+", "A", "A-", 
                        "BBB+", "BBB", "BBB-").contains(creditRating);
}
```

**3. KOFIA 보고 의무 이행**
```java
// 거래 후 자동 KOFIA 보고
boolean reported = tradingUseCase.reportTransactionToKofia(transactionId);

// 미보고 거래 배치 처리  
int processed = tradingUseCase.processUnreportedTransactions();
```

### 기술 구현

**1. 헥사고날 아키텍처**
- 도메인 로직과 기술 구현 분리 위해 도입
- 테스트 가능한 순수 Java 도메인 모델
- 어댑터 패턴으로 외부 시스템 연동

**2. JPA 성능 최적화**
- Entity Auditing 설정 (생성/수정 시간 관리)
- 배치 처리: `batch_size: 20`
- 인덱스 설정: 자주 조회 예상되는 ISIN, 발행자, 만기일

**3. 전역 예외 처리**
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    // 비즈니스 예외, 검증 오류, 시스템 오류 통합 처리
}
```

**4. API 문서화**
- Swagger 3.0

## 통계 및 리포팅

### 실시간 통계 API
```
GET /api/v1/bonds/stats/distribution/issuer    # 발행자별 분포
GET /api/v1/bonds/stats/distribution/type      # 채권 종류별 분포  
GET /api/v1/bonds/stats/average-coupon-rate    # 평균 쿠폰율
```

### 거래 통계 API
```java
public TradingStatsDto getDailyTradingStats(String customerId, LocalDate date) {
    // 일일 매입/매도 금액, 거래 건수, 잔여 한도 제공
}
```
## 환경 설정

### 환경별 설정 
- **로컬**: H2 + DEBUG 로그 + 낮은 거래한도 고려
- **테스트**: H2 + INFO 로그 + 빠른 타임아웃  고려
- **운영**: MySQL + WARN 로그 + 보안 고려

### 배치 작업 스케줄링
```yaml
bond:
  backoffice:
    interest-calculation-schedule: "0 0 1 * * ?"  # 매월 1일 이자 계산
    maturity-process-schedule: "0 0 2 * * ?"      # 매일 만기 처리
    kofia-report-schedule: "0 */30 * * * ?"       # 30분마다 KOFIA 보고
```

### 시스템 한계값 설정
```yaml
bond:
  backoffice:
    max-daily-trading-amount: 10000000000   # 일일 최대 거래한도 100억
    large-transaction-threshold: 1000000000  # 대량거래 기준 10억
    transaction-retry-count: 3              # 거래 재시도 횟수
    circuit-breaker-failure-threshold: 30   # Circuit Breaker 임계치
```
