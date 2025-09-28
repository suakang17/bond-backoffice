package com.bank.bondbackoffice.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 정산(Settlement) 엔티티
 * 카카오뱅크 채권 백오피스의 DVP(Delivery vs Payment) 정산 처리
 * 
 * 주요 기능:
 * - T+1 정산 처리 (KSD 연계)
 * - DVP 방식으로 증권과 자금 동시 결제
 * - 정산 실패 시 롤백 및 재처리
 * - BOK-Wire+ 자금 결제 연계
 * 
 * 업무 가정:
 * - KSD(한국예탁결제원) 정산 시스템 연계
 * - 정산 수수료 0.001646% 적용
 * - 정산 실패 시 3회까지 재처리
 */
@Entity
@Table(name = "settlements", indexes = {
    @Index(name = "idx_settlement_transaction", columnList = "transaction_id"),
    @Index(name = "idx_settlement_date_status", columnList = "settlement_date,status"),
    @Index(name = "idx_settlement_ksd_ref", columnList = "ksd_reference_number", unique = true)
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"transaction"})
public class Settlement {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "settlement_id")
    private Long id;
    
    /**
     * 거래 참조 (일대일 관계)
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false, unique = true, 
                foreignKey = @ForeignKey(name = "fk_settlement_transaction"))
    private Transaction transaction;
    
    /**
     * KSD 참조번호
     * 한국예탁결제원에서 발행하는 정산 참조번호
     */
    @Column(name = "ksd_reference_number", unique = true, length = 30)
    private String ksdReferenceNumber;
    
    /**
     * 정산일
     * 실제 증권과 자금이 이동하는 날짜 (T+1)
     */
    @Column(name = "settlement_date", nullable = false)
    private java.time.LocalDate settlementDate;
    
    /**
     * 정산 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private SettlementStatus status = SettlementStatus.PENDING;
    
    /**
     * 증권 이동 상태 (Delivery)
     * 채권 증권의 소유권 이전 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    @Builder.Default
    private DeliveryStatus deliveryStatus = DeliveryStatus.PENDING;
    
    /**
     * 자금 이동 상태 (Payment)
     * 현금 결제 상태
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    /**
     * 정산 금액 (KRW)
     * 실제 이동되는 자금 금액
     */
    @Column(name = "settlement_amount", nullable = false, precision = 20, scale = 2)
    private BigDecimal settlementAmount;
    
    /**
     * KSD 정산 수수료 (KRW)
     * 거래액 × 0.001646%
     */
    @Column(name = "ksd_fee", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal ksdFee = BigDecimal.ZERO;
    
    /**
     * 순 정산금액 (KRW)
     * settlementAmount ± ksdFee
     */
    @Column(name = "net_settlement_amount", nullable = false, precision = 20, scale = 2)
    private BigDecimal netSettlementAmount;
    
    /**
     * BOK-Wire+ 참조번호
     * 한국은행 자금 결제 시스템 참조번호
     */
    @Column(name = "bok_wire_reference", length = 30)
    private String bokWireReference;
    
    /**
     * 정산 처리 시작 시간
     */
    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;
    
    /**
     * 정산 완료 시간
     */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    /**
     * 정산 실패 사유
     */
    @Column(name = "failure_reason", length = 500)
    private String failureReason;
    
    /**
     * 재처리 횟수
     * 최대 3회까지 재처리 시도
     */
    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;
    
    /**
     * 최종 재처리 시간
     */
    @Column(name = "last_retry_at")
    private LocalDateTime lastRetryAt;
    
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
     * 정산 처리 시작
     */
    public void startProcessing() {
        if (!SettlementStatus.PENDING.equals(this.status)) {
            throw new IllegalStateException("대기 중인 정산만 처리할 수 있습니다.");
        }
        
        this.status = SettlementStatus.PROCESSING;
        this.processingStartedAt = LocalDateTime.now();
        
        // KSD 수수료 계산 (거래액 × 0.001646%)
        this.ksdFee = this.settlementAmount
            .multiply(new BigDecimal("0.001646"))
            .divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
        
        // 순 정산금액 계산
        calculateNetSettlementAmount();
    }
    
    /**
     * 증권 이동 완료
     * @param ksdRef KSD 참조번호
     */
    public void completeDelivery(String ksdRef) {
        if (!SettlementStatus.PROCESSING.equals(this.status)) {
            throw new IllegalStateException("처리 중인 정산만 증권 이동을 완료할 수 있습니다.");
        }
        
        this.deliveryStatus = DeliveryStatus.COMPLETED;
        this.ksdReferenceNumber = ksdRef;
        
        // 증권과 자금 모두 완료 시 정산 완료 처리
        checkAndCompleteSettlement();
    }
    
    /**
     * 자금 이동 완료
     * @param bokRef BOK-Wire+ 참조번호
     */
    public void completePayment(String bokRef) {
        if (!SettlementStatus.PROCESSING.equals(this.status)) {
            throw new IllegalStateException("처리 중인 정산만 자금 이동을 완료할 수 있습니다.");
        }
        
        this.paymentStatus = PaymentStatus.COMPLETED;
        this.bokWireReference = bokRef;
        
        // 증권과 자금 모두 완료 시 정산 완료 처리
        checkAndCompleteSettlement();
    }
    
    /**
     * DVP 정산 완료 확인
     */
    private void checkAndCompleteSettlement() {
        if (DeliveryStatus.COMPLETED.equals(this.deliveryStatus) && 
            PaymentStatus.COMPLETED.equals(this.paymentStatus)) {
            
            this.status = SettlementStatus.COMPLETED;
            this.completedAt = LocalDateTime.now();
        }
    }
    
    /**
     * 정산 실패 처리
     * @param reason 실패 사유
     */
    public void fail(String reason) {
        this.status = SettlementStatus.FAILED;
        this.failureReason = reason;
        this.completedAt = LocalDateTime.now();
        
        // 부분 실패 시 상태 초기화
        if (DeliveryStatus.COMPLETED.equals(this.deliveryStatus)) {
            this.deliveryStatus = DeliveryStatus.FAILED;
        }
        if (PaymentStatus.COMPLETED.equals(this.paymentStatus)) {
            this.paymentStatus = PaymentStatus.FAILED;
        }
    }
    
    /**
     * 정산 재처리
     * @return 재처리 가능 여부
     */
    public boolean retry() {
        if (this.retryCount >= 3) {
            return false; // 최대 재처리 횟수 초과
        }
        
        if (!SettlementStatus.FAILED.equals(this.status)) {
            throw new IllegalStateException("실패한 정산만 재처리할 수 있습니다.");
        }
        
        // 재처리 카운트 증가
        this.retryCount++;
        this.lastRetryAt = LocalDateTime.now();
        
        // 상태 초기화
        this.status = SettlementStatus.PENDING;
        this.deliveryStatus = DeliveryStatus.PENDING;
        this.paymentStatus = PaymentStatus.PENDING;
        this.failureReason = null;
        this.processingStartedAt = null;
        this.completedAt = null;
        
        return true;
    }
    
    /**
     * 순 정산금액 계산
     * 매입: 정산금액 + KSD 수수료
     * 매도: 정산금액 - KSD 수수료
     */
    private void calculateNetSettlementAmount() {
        if (this.transaction.isPurchaseTransaction()) {
            this.netSettlementAmount = this.settlementAmount.add(this.ksdFee);
        } else {
            this.netSettlementAmount = this.settlementAmount.subtract(this.ksdFee);
        }
    }
    
    /**
     * DVP 정산 가능 여부 확인
     * @return 정산 가능 여부
     */
    public boolean canSettle() {
        return SettlementStatus.PENDING.equals(this.status) &&
               this.settlementDate != null &&
               this.settlementAmount != null &&
               this.settlementAmount.compareTo(BigDecimal.ZERO) > 0;
    }
    
    /**
     * 정산 완료 여부
     * @return true if 정산 완료
     */
    public boolean isCompleted() {
        return SettlementStatus.COMPLETED.equals(this.status);
    }
    
    /**
     * 재처리 가능 여부
     * @return true if 재처리 가능
     */
    public boolean canRetry() {
        return SettlementStatus.FAILED.equals(this.status) && this.retryCount < 3;
    }
    
    // =================================
    // 정적 유틸리티 메서드
    // =================================
    
    /**
     * KSD 참조번호 생성
     * 형식: KSD + YYYYMMDD + 4자리 순번
     * 예시: KSD202501010001
     * 
     * @param settlementDate 정산일
     * @param sequence 순번 (1부터 시작)
     * @return KSD 참조번호
     */
    public static String generateKsdReference(LocalDate settlementDate, int sequence) {
        return String.format("KSD%s%04d", 
            settlementDate.format(DateTimeFormatter.ofPattern("yyyyMMdd")), 
            sequence);
    }
    
    // =================================
    // 열거형 정의
    // =================================
    
    public enum SettlementStatus {
        PENDING("대기"),
        PROCESSING("처리중"),
        COMPLETED("완료"),
        FAILED("실패"),
        CANCELLED("취소");
        
        @Getter
        private final String description;
        
        SettlementStatus(String description) {
            this.description = description;
        }
    }
    
    public enum DeliveryStatus {
        PENDING("대기"),
        PROCESSING("처리중"),
        COMPLETED("완료"),
        FAILED("실패");
        
        @Getter
        private final String description;
        
        DeliveryStatus(String description) {
            this.description = description;
        }
    }
    
    public enum PaymentStatus {
        PENDING("대기"),
        PROCESSING("처리중"),
        COMPLETED("완료"),
        FAILED("실패");
        
        @Getter
        private final String description;
        
        PaymentStatus(String description) {
            this.description = description;
        }
    }
}
