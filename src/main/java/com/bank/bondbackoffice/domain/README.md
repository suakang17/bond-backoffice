# Domain Layer

## 개요
Domain Layer는 채권 백오피스의 **핵심 비즈니스 로직**을 담당하는 계층입니다. 
외부 기술에 의존하지 않는 순수한 Java 코드로 구성되어, 비즈니스 규칙의 명확성과 테스트 가능성을 보장합니다.

## 패키지 구조

### Entity (`entity/`)
채권 백오피스의 핵심 도메인 객체들

#### `Bond.java` - 채권 엔티티
**비즈니스 책임**: 채권의 기본 정보와 금융 계산 로직
```java
// 투자등급 판별 로직
public boolean isInvestmentGrade() {
    return creditRating.isInvestmentGrade();
}

// 이자 계산 (실제 금융업계 표준)
public BigDecimal calculateAccruedInterest(LocalDate settlementDate) {
    // 연 360일 기준 vs 실제 일수 계산
}
```

**적용 기술**:
- Enum 타입으로 채권 분류 및 상태 관리
- BigDecimal 사용으로 계산 정확성 보장

#### `Portfolio.java` - 포트폴리오 엔티티  
**비즈니스 책임**: 고객별 채권 보유 현황과 수익률 계산
```java
// 평균 매입가 계산
public void updateAveragePurchasePrice(BigDecimal newPurchaseAmount, int newQuantity) {
    // 가중평균 계산으로 정확한 매입가 산출
}

// 현재 손익 계산
public BigDecimal calculateUnrealizedProfitLoss() {
    return currentValue.subtract(totalPurchaseAmount);
}
```

**적용 기술**:
- `@Version` 어노테이션으로 동시성 제어 (낙관적 락)
- 복합 유니크 제약조건 (고객ID + 채권ID + 계좌번호)

#### `Transaction.java` - 거래 엔티티
**비즈니스 책임**: 채권 매매 거래의 상태와 금액 관리
```java
// 거래 확인 처리
public void confirm() {
    validateTransactionStatus();
    this.status = TransactionStatus.CONFIRMED;
    this.executionTime = LocalDateTime.now();
}

// 거래 취소 검증 
public boolean canCancel() {
    return status == TransactionStatus.PENDING && 
           tradeDate.equals(LocalDate.now());
}
```

#### `Settlement.java` - 정산 엔티티
**비즈니스 책임**: DVP(Delivery vs Payment) 정산 처리
```java
// 정산 처리 시작
public void startProcessing() {
    this.status = SettlementStatus.PROCESSING;
    this.processingStartedAt = LocalDateTime.now();
}

// 정산 실패 처리
public void fail(String reason) {
    this.status = SettlementStatus.FAILED;
    this.failureReason = reason;
    this.retryCount++;
}
```

### Service (`service/`)
도메인 서비스 인터페이스와 구현체

#### `BondDomainService.java`
**비즈니스 책임**: 채권 관련 복합 비즈니스 로직
- 투자등급 채권 필터링
- 만기 임박 채권 조회  
- 이자 계산 배치 처리

#### `TradingDomainService.java`  
**비즈니스 책임**: 거래 관련 복합 비즈니스 로직
- 매도 가능성 검증 (보유 수량 vs 매도 수량)
- 일일 거래 한도 확인
- 대량 거래 모니터링

**성능 최적화**:
```java
// 일일 거래량 조회 시 인덱스 활용
@Query("SELECT SUM(t.transactionAmount) FROM Transaction t " +
       "WHERE t.customerId = :customerId AND t.tradeDate = :date")
BigDecimal getTodayTransactionTotal(String customerId, LocalDate date);
```

#### `SettlementDomainService.java`
**비즈니스 책임**: 정산 관련 비즈니스 로직  
- DVP 정산 스케줄링
- 정산 실패 재처리 로직
- KSD 연동 상태 관리

### Repository (`repository/`)
도메인 객체의 영속성 인터페이스

```java
public interface BondRepository {
    List<Bond> findInvestmentGradeBonds();
    List<Bond> findNearMaturityBonds(LocalDate fromDate, LocalDate toDate);
    Optional<Bond> findByIsinCode(String isinCode);
}
```

### Exception (`exception/`)
도메인 전용 예외 클래스

#### `BondBackofficeException.java` - 최상위 도메인 예외
**설계 원칙**: 
- 비즈니스 예외와 시스템 예외 구분
- 명확한 에러 메시지로 디버깅 효율성 향상

#### 구체적 예외 클래스들
```java
// 잔고 부족 예외
public class InsufficientBalanceException extends BondBackofficeException {
    public InsufficientBalanceException(String customerId, BigDecimal available, BigDecimal requested) {
        super(String.format("잔고 부족: 고객 %s, 가용잔고 %s, 요청금액 %s", 
                          customerId, available, requested));
    }
}

// 유효하지 않은 거래 예외  
public class InvalidTransactionException extends BondBackofficeException {
    // 거래 검증 실패 시 구체적 사유 제공
}

// 정산 처리 예외
public class SettlementProcessingException extends BondBackofficeException {
    // KSD 연동 오류, 정산 시스템 장애 등
}
```

## 설계 

### 1. 도메인 주도 설계 (DDD)
- **도메인 모델의 풍부함**: 단순 데이터 홀더가 아닌 비즈니스 로직 포함
- **경계 컨텍스트**: 채권, 거래, 정산 도메인의 명확한 분리

### 2. 순수성 보장
- 외부 프레임워크 의존성 최소화
- 비즈니스 로직의 테스트 가능성
- 기술 변경의 영향 격리

### 3. 금융 도메인 특화
- BigDecimal 사용으로 계산 정확성 보장
- 감사 추적을 위한 이벤트 기록

## 테스트 전략

### 단위 테스트 (도메인 로직)
```java
@Test
void 투자등급_채권_판별_테스트() {
    // given
    Bond bond = Bond.builder()
        .creditRating("BBB+")
        .build();
    
    // when & then
    assertThat(bond.isInvestmentGrade()).isTrue();
}
```

### 도메인 서비스 테스트
```java
@Test
void 매도_가능_수량_검증_테스트() {
    // 포트폴리오 보유량 vs 매도 주문량 검증
}
```
