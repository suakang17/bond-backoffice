package com.bank.bondbackoffice.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 거래(Transaction) 엔티티
 * 카카오뱅크 채권 백오피스의 채권 매매 거래 내역 관리
 * 
 * 주요 기능:
 * - 채권 매매 거래 기록 및 추적
 * - KOFIA 15분 내 보고 준수
 * - 거래 확인 및 정산 연계
 * - DVP(Delivery vs Payment) 처리 지원
 * 
 * 업무 가정:
 * - T+1 정산 (거래일 다음날 결제)
 * - KRX/K-Bond 플랫폼 구분
 * - 브로커 수수료 별도 관리
 */
@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_transaction_portfolio", columnList = "portfolio_id"),
    @Index(name = "idx_transaction_type_status", columnList = "transaction_type,status"),
    @Index(name = "idx_transaction_execution_time", columnList = "execution_time"),
    @Index(name = "idx_transaction_trade_date", columnList = "trade_date")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"portfolio"})
public class Transaction {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long id;
    
    /**
     * 거래 참조번호 (카카오뱅크 내부 거래번호)
     * 형식: "TXN" + YYYYMMDD + 순번 (예: TXN20241201001)
     */
    @Column(name = "transaction_reference", unique = true, nullable = false, length = 20)
    private String transactionReference;
    
    /**
     * 포트폴리오 참조
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaction_portfolio"))
    private Portfolio portfolio;
    
    /**
     * 거래 유형
     * BUY: 매입, SELL: 매도, INTEREST: 이자수취, REDEMPTION: 상환
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;
    
    /**
     * 거래 수량 (구좌 단위)
     */
    @Column(name = "quantity", nullable = false)
    private Integer quantity;
    
    /**
     * 거래 단가 (구좌당 KRW)
     */
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;
    
    /**
     * 거래 금액 (KRW)
     * = quantity × unitPrice
     */
    @Column(name = "transaction_amount", nullable = false, precision = 20, scale = 2)
    private BigDecimal transactionAmount;
    
    /**
     * 수수료 (KRW)
     * 브로커 수수료, 거래소 수수료 합계
     */
    @Column(name = "commission", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal commission = BigDecimal.ZERO;
    
    /**
     * 순거래금액 (KRW)
     * 매입: transactionAmount + commission
     * 매도: transactionAmount - commission
     */
    @Column(name = "net_amount", nullable = false, precision = 20, scale = 2)
    private BigDecimal netAmount;
    
    /**
     * 거래 실행 시간
     */
    @Column(name = "execution_time", nullable = false)
    private LocalDateTime executionTime;
    
    /**
     * 거래일 (T+0)
     * 거래가 실행된 날짜 (휴일 제외)
     */
    @Column(name = "trade_date", nullable = false)
    private java.time.LocalDate tradeDate;
    
    /**
     * 결제일 (T+1)
     * 실제 돈과 증권이 교환되는 날짜
     */
    @Column(name = "settlement_date")
    private java.time.LocalDate settlementDate;
    
    /**
     * 거래 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;
    
    /**
     * 거래 플랫폼
     * KRX: 한국거래소, K_BOND: KOFIA K-Bond, OTC: 장외거래
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "trading_platform", length = 20)
    private TradingPlatform tradingPlatform;
    
    /**
     * 상대방 (거래상대방)
     * 예: "한국투자증권", "삼성증권"
     */
    @Column(name = "counterparty", length = 100)
    private String counterparty;
    
    /**
     * KOFIA 보고 여부
     * 15분 내 보고 의무 준수 확인
     */
    @Column(name = "kofia_reported")
    @Builder.Default
    private Boolean kofiaReported = false;
    
    /**
     * KOFIA 보고 시간
     */
    @Column(name = "kofia_reported_at")
    private LocalDateTime kofiaReportedAt;
    
    /**
     * 거래 메모
     * 특이사항, 취소사유 등
     */
    @Column(name = "memo", length = 500)
    private String memo;
    
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // =================================
    // 비즈니스 로직 (도메인 메서드)
    // =================================
    
    /**
     * 거래 확인 처리
     * KOFIA 15분 내 보고 규정 준수
     */
    public void confirm() {
        if (!TransactionStatus.PENDING.equals(this.status)) {
            throw new IllegalStateException("대기 중인 거래만 확인할 수 있습니다.");
        }
        
        this.status = TransactionStatus.CONFIRMED;
        
        // 정산일 계산 (T+1, 휴일 제외 로직은 별도 서비스에서 처리)
        this.settlementDate = this.tradeDate.plusDays(1);
    }
    
    /**
     * 거래 취소
     * @param reason 취소 사유
     */
    public void cancel(String reason) {
        if (TransactionStatus.SETTLED.equals(this.status)) {
            throw new IllegalStateException("이미 정산된 거래는 취소할 수 없습니다.");
        }
        
        this.status = TransactionStatus.CANCELLED;
        this.memo = (this.memo != null ? this.memo + " | " : "") + "취소사유: " + reason;
    }
    
    /**
     * 정산 완료 처리
     */
    public void settle() {
        if (!TransactionStatus.CONFIRMED.equals(this.status)) {
            throw new IllegalStateException("확인된 거래만 정산할 수 있습니다.");
        }
        
        this.status = TransactionStatus.SETTLED;
    }
    
    /**
     * KOFIA 보고 처리
     */
    public void reportToKofia() {
        if (this.kofiaReported) {
            throw new IllegalStateException("이미 KOFIA에 보고된 거래입니다.");
        }
        
        // 15분 내 보고 여부 확인
        LocalDateTime reportDeadline = this.executionTime.plusMinutes(15);
        LocalDateTime now = LocalDateTime.now();
        
        this.kofiaReported = true;
        this.kofiaReportedAt = now;
        
        if (now.isAfter(reportDeadline)) {
            this.memo = (this.memo != null ? this.memo + " | " : "") + "지연보고 (15분 초과)";
        }
    }
    
    /**
     * 순거래금액 계산
     * 매입: 거래금액 + 수수료
     * 매도: 거래금액 - 수수료
     */
    public void calculateNetAmount() {
        if (TransactionType.BUY.equals(this.transactionType) || 
            TransactionType.REDEMPTION.equals(this.transactionType)) {
            this.netAmount = this.transactionAmount.add(this.commission);
        } else {
            this.netAmount = this.transactionAmount.subtract(this.commission);
        }
    }
    
    /**
     * 거래 유효성 검증
     * @return 검증 결과
     */
    public boolean isValidTransaction() {
        return this.quantity > 0 && 
               this.unitPrice.compareTo(BigDecimal.ZERO) > 0 &&
               this.transactionAmount.compareTo(BigDecimal.ZERO) > 0 &&
               this.executionTime != null &&
               this.tradeDate != null;
    }
    
    /**
     * 매입 거래 여부
     * @return true if 매입 또는 상환
     */
    public boolean isPurchaseTransaction() {
        return TransactionType.BUY.equals(this.transactionType) || 
               TransactionType.REDEMPTION.equals(this.transactionType);
    }
    
    /**
     * 매도 거래 여부  
     * @return true if 매도
     */
    public boolean isSaleTransaction() {
        return TransactionType.SELL.equals(this.transactionType);
    }
    
    /**
     * KOFIA 보고 지연 여부
     * @return true if 15분 초과
     */
    public boolean isKofiaReportDelayed() {
        if (!this.kofiaReported || this.kofiaReportedAt == null) {
            return false;
        }
        
        return this.kofiaReportedAt.isAfter(this.executionTime.plusMinutes(15));
    }
    
    /**
     * 거래 참조번호 생성
     * @param tradeDate 거래일
     * @param sequence 일련번호
     * @return 거래참조번호
     */
    public static String generateTransactionReference(java.time.LocalDate tradeDate, int sequence) {
        return String.format("TXN%s%03d", 
            tradeDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")), 
            sequence);
    }
    
    // =================================
    // 열거형 정의
    // =================================
    
    public enum TransactionType {
        BUY("매입"),
        SELL("매도"),
        INTEREST("이자수취"),
        REDEMPTION("상환");
        
        @Getter
        private final String description;
        
        TransactionType(String description) {
            this.description = description;
        }
    }
    
    public enum TransactionStatus {
        PENDING("대기"),
        CONFIRMED("확인"),
        SETTLED("정산완료"),
        CANCELLED("취소"),
        FAILED("실패");
        
        @Getter
        private final String description;
        
        TransactionStatus(String description) {
            this.description = description;
        }
    }
    
    public enum TradingPlatform {
        KRX("한국거래소"),
        K_BOND("KOFIA K-Bond"),
        OTC("장외거래");
        
        @Getter
        private final String description;
        
        TradingPlatform(String description) {
            this.description = description;
        }
    }
}
