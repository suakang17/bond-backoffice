# Application Layer

## 개요
Application Layer는 **도메인 로직을 조합하여 비즈니스 유스케이스를 구현**하는 계층입니다. 외부 요청을 도메인 언어로 번역하고, 트랜잭션 경계를 설정하며, 도메인 간 상호작용을 조율합니다.

## 패키지 구조

### UseCase (`usecase/`)
비즈니스 유스케이스 인터페이스와 구현체

#### `BondManagementUseCase.java`
**비즈니스 목적**: 채권 관리 업무의 전체 워크플로 제공

**핵심 유스케이스**:
```java
// 채권 등록 워크플로
BondResponseDto registerBond(BondCreateDto createDto) {
    // 1. 비즈니스 검증 (ISIN 코드 중복, 필수값 체크)
    // 2. 도메인 객체 생성 및 저장
    // 3. 응답 DTO 변환
}

// 만기 채권 배치 처리
BatchProcessResultDto processMaturedBonds() {
    // 1. 만기 도래 채권 조회
    // 2. 포트폴리오 상태 업데이트  
    // 3. 정산 프로세스 시작
    // 4. 결과 집계 및 알림
}
```

**트랜잭션 설계**:
- `@Transactional`: 유스케이스 단위의 트랜잭션 경계
- `readOnly = true`: 조회 전용 유스케이스 성능 최적화
- 배치 처리 시 chunk 단위 커밋으로 메모리 효율성

#### `TradingUseCase.java`
**비즈니스 목적**: 채권 거래의 전체 라이프사이클 관리

**핵심 유스케이스**:
```java
// 매입 주문 처리
TransactionResponseDto processBuyOrder(BuyOrderDto orderDto) {
    // 1. 거래 한도 검증
    // 2. 포트폴리오 업데이트
    // 3. 거래 기록 생성
    // 4. 정산 스케줄링
}

// 매도 주문 처리  
TransactionResponseDto processSellOrder(SellOrderDto orderDto) {
    // 1. 보유 수량 검증 (공매도 방지)
    // 2. 매도 가능성 확인
    // 3. 포트폴리오 수량 차감
    // 4. 거래 확정 및 정산 준비
}

// KOFIA 보고 자동화
ReportResultDto reportToKofia(String transactionId) {
    // 1. 보고 대상 거래 검증
    // 2. KOFIA 형식 데이터 변환
    // 3. 외부 API 호출
    // 4. 보고 결과 기록
}
```

### DTO (`dto/`)
계층 간 데이터 전송 객체

#### Request DTO들
**설계 원칙**: 
- 입력 검증 어노테이션으로 방어적 프로그래밍
- 도메인 객체와 분리하여 API 변경의 영향 격리

```java
@Data
public class BondCreateDto {
    @NotBlank(message = "ISIN 코드는 필수입니다")
    @Pattern(regexp = "^KR\\d{10}$", message = "ISIN 코드는 KR로 시작하는 12자리여야 합니다")
    private String isinCode;
    
    @NotBlank
    private String bondName;
    
    @NotNull
    @DecimalMin(value = "0.0001", message = "쿠폰율은 0보다 커야 합니다")
    private BigDecimal couponRate;
    
    @NotNull
    @Future(message = "만기일은 미래 날짜여야 합니다")
    private LocalDate maturityDate;
}
```

## 설계 원칙

### 1. 관심사의 분리
**도메인 로직 vs 애플리케이션 로직**:
- **도메인**: "이 거래가 유효한가?" (비즈니스 규칙)
- **애플리케이션**: "거래 처리 전체 워크플로" (조합과 조율)

### 2. 트랜잭션 경계 설정
```java
@Transactional
public TransactionResponseDto processBuyOrder(BuyOrderDto orderDto) {
    // 전체 매입 프로세스가 하나의 트랜잭션으로 처리
    // 1. 검증 실패 시 전체 롤백
    // 2. 포트폴리오 업데이트와 거래 기록 생성의 원자성 보장
}

@Transactional(readOnly = true)
public List<BondResponseDto> searchBonds(BondSearchDto searchDto) {
    // 읽기 전용 트랜잭션으로 성능 최적화
}
```

## 테스트 전략

### 1. 유스케이스 통합 테스트
```java
@SpringBootTest
@TestPropertySource(locations = "classpath:application-test.yml")
class TradingUseCaseTest {
    
    @Test
    @Transactional
    void 매입_주문_처리_성공_테스트() {
        // given
        BuyOrderDto orderDto = BuyOrderDto.builder()
            .customerId("CUST001")
            .isinCode("KR1234567890")
            .quantity(100)
            .unitPrice(new BigDecimal("10000"))
            .build();
        
        // when
        TransactionResponseDto result = tradingUseCase.processBuyOrder(orderDto);
        
        // then
        assertThat(result.getStatus()).isEqualTo(TransactionStatus.CONFIRMED);
        // 포트폴리오 업데이트 검증
        // 거래 기록 생성 검증
    }
}
```

## 향후 개선 계획

### 1. CQRS 도입
```java
// Command 측 - 쓰기 최적화
public interface TradingCommandService {
    TransactionId processBuyOrder(BuyOrderDto orderDto);
    void cancelTransaction(TransactionId transactionId);
}

// Query 측 - 읽기 최적화  
public interface TradingQueryService {
    List<TransactionSummaryDto> getTransactionHistory(String customerId);
    TradingStatsDto getTradingStats(LocalDate date);
}
```

### 2. 이벤트 기반 아키텍처 확장
```java
@EventListener
public void handleTransactionConfirmed(TransactionConfirmedEvent event) {
    // 1. 정산 프로세스 시작
    // 2. 리스크 모니터링 업데이트
    // 3. 외부 시스템 알림
}
```
