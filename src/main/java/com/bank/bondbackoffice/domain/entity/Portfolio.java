package com.bank.bondbackoffice.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * 포트폴리오 엔티티
 * 카카오뱅크 채권 백오피스에서 관리하는 고객별/계좌별 채권 보유 현황
 * 
 * 주요 기능:
 * - 고객별 채권 보유 수량 및 평가액 관리
 * - 매입가격 및 평가손익 계산
 * - 포트폴리오 위험관리 (집중도, 만기 등)
 * 
 * 업무 가정:
 * - 1개 고객이 동일 채권을 여러 번 매입 시 평균단가 적용
 * - 평가가격은 일 1회 업데이트 (배치)
 * - 최소 거래 단위: 1구좌 (10,000원)
 */
@Entity
@Table(name = "portfolios", indexes = {
    @Index(name = "idx_portfolio_customer", columnList = "customer_id"),
    @Index(name = "idx_portfolio_bond", columnList = "bond_id"),
    @Index(name = "idx_portfolio_account", columnList = "account_number"),
    @Index(name = "uk_portfolio_customer_bond_account", columnList = "customer_id,bond_id,account_number", unique = true)
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@ToString(exclude = {"bond"})  // 순환참조 방지
public class Portfolio {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "portfolio_id")
    private Long id;
    
    /**
     * 낙관적 락 버전 (동시성 제어)
     * 거래 시 포트폴리오 수량 변경에 대한 충돌 감지
     */
    @Version
    @Column(name = "version")
    private Long version;
    
    /**
     * 고객 ID (카카오뱅크 고객 식별자)
     */
    @Column(name = "customer_id", nullable = false, length = 50)
    private String customerId;
    
    /**
     * 계좌번호 (채권 전용 계좌)
     * 형식: "1002-12-123456" (카카오뱅크 채권계좌 형식)
     */
    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;
    
    /**
     * 채권 정보 (다대일 관계)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bond_id", nullable = false, foreignKey = @ForeignKey(name = "fk_portfolio_bond"))
    private Bond bond;
    
    /**
     * 보유 수량 (구좌 단위)
     * 1구좌 = 액면가 10,000원
     */
    @Column(name = "quantity", nullable = false)
    @Builder.Default
    private Integer quantity = 0;
    
    /**
     * 평균 매입가 (구좌당 KRW)
     * 여러 번 매입 시 가중평균으로 계산
     */
    @Column(name = "avg_purchase_price", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal avgPurchasePrice = BigDecimal.ZERO;
    
    /**
     * 총 매입금액 (KRW)
     * = quantity × avgPurchasePrice
     */
    @Column(name = "total_purchase_amount", precision = 20, scale = 2)
    @Builder.Default
    private BigDecimal totalPurchaseAmount = BigDecimal.ZERO;
    
    /**
     * 현재 평가가 (구좌당 KRW)
     * 일 1회 시가평가 업데이트 (배치 처리)
     */
    @Column(name = "current_price", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal currentPrice = BigDecimal.ZERO;
    
    /**
     * 현재 평가금액 (KRW)
     * = quantity × currentPrice
     */
    @Column(name = "current_value", precision = 20, scale = 2)
    @Builder.Default
    private BigDecimal currentValue = BigDecimal.ZERO;
    
    /**
     * 미수 이자 (KRW)
     * 마지막 쿠폰 지급일 이후 누적된 이자
     */
    @Column(name = "accrued_interest", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal accruedInterest = BigDecimal.ZERO;
    
    /**
     * 포트폴리오 상태
     * ACTIVE: 정상, BLOCKED: 거래제한, CLOSED: 해지
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private PortfolioStatus status = PortfolioStatus.ACTIVE;
    
    /**
     * 최종 거래일시
     */
    @Column(name = "last_transaction_at")
    private LocalDateTime lastTransactionAt;
    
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
     * 채권 수량 추가 (거래용 메서드)
     * @param additionalQuantity 추가할 수량
     */
    public void addQuantity(Integer additionalQuantity) {
        if (additionalQuantity == null || additionalQuantity <= 0) {
            throw new IllegalArgumentException("추가할 수량은 0보다 커야 합니다.");
        }
        this.quantity += additionalQuantity;
        this.lastTransactionAt = LocalDateTime.now();
    }
    
    /**
     * 채권 수량 차감 (거래용 메서드)
     * @param subtractQuantity 차감할 수량
     */
    public void subtractQuantity(Integer subtractQuantity) {
        if (subtractQuantity == null || subtractQuantity <= 0) {
            throw new IllegalArgumentException("차감할 수량은 0보다 커야 합니다.");
        }
        if (subtractQuantity > this.quantity) {
            throw new IllegalArgumentException("차감할 수량이 보유 수량을 초과할 수 없습니다.");
        }
        this.quantity -= subtractQuantity;
        this.lastTransactionAt = LocalDateTime.now();
    }
    
    /**
     * 채권 매입 처리 (수량 증가 + 평균가 재계산)
     * @param purchaseQuantity 매입 수량
     * @param purchasePrice 매입가격 (구좌당)
     */
    public void addPosition(Integer purchaseQuantity, BigDecimal purchasePrice) {
        if (purchaseQuantity == null || purchaseQuantity <= 0) {
            throw new IllegalArgumentException("매입 수량은 0보다 커야 합니다.");
        }
        if (purchasePrice == null || purchasePrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("매입가격은 0보다 커야 합니다.");
        }
        
        // 가중평균 매입가 계산
        BigDecimal newTotalAmount = purchasePrice.multiply(BigDecimal.valueOf(purchaseQuantity));
        BigDecimal totalAmount = this.totalPurchaseAmount.add(newTotalAmount);
        Integer totalQuantity = this.quantity + purchaseQuantity;
        
        this.avgPurchasePrice = totalAmount.divide(BigDecimal.valueOf(totalQuantity), 2, RoundingMode.HALF_UP);
        this.totalPurchaseAmount = totalAmount;
        this.quantity = totalQuantity;
        this.lastTransactionAt = LocalDateTime.now();
    }
    
    /**
     * 채권 매도 처리
     * @param sellQuantity 매도 수량
     */
    public void reducePosition(Integer sellQuantity) {
        if (sellQuantity == null || sellQuantity <= 0) {
            throw new IllegalArgumentException("매도 수량은 0보다 커야 합니다.");
        }
        if (sellQuantity > this.quantity) {
            throw new IllegalArgumentException("매도 수량이 보유 수량을 초과할 수 없습니다.");
        }
        
        // 비례 감소
        BigDecimal sellRatio = BigDecimal.valueOf(sellQuantity).divide(BigDecimal.valueOf(this.quantity), 10, RoundingMode.HALF_UP);
        BigDecimal sellAmount = this.totalPurchaseAmount.multiply(sellRatio);
        
        this.quantity -= sellQuantity;
        this.totalPurchaseAmount = this.totalPurchaseAmount.subtract(sellAmount);
        this.lastTransactionAt = LocalDateTime.now();
        
        // 전량 매도 시 포지션 정리
        if (this.quantity == 0) {
            this.avgPurchasePrice = BigDecimal.ZERO;
            this.totalPurchaseAmount = BigDecimal.ZERO;
            this.currentValue = BigDecimal.ZERO;
            this.accruedInterest = BigDecimal.ZERO;
        }
    }
    
    /**
     * 평가액 업데이트 (배치에서 호출)
     * @param marketPrice 시장가격 (구좌당)
     */
    public void updateMarketValue(BigDecimal marketPrice) {
        if (marketPrice == null || marketPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("시장가격은 0 이상이어야 합니다.");
        }
        
        this.currentPrice = marketPrice;
        this.currentValue = marketPrice.multiply(BigDecimal.valueOf(quantity));
    }
    
    /**
     * 미수 이자 업데이트
     * @param accruedAmount 미수 이자액
     */
    public void updateAccruedInterest(BigDecimal accruedAmount) {
        if (accruedAmount == null || accruedAmount.compareTo(BigDecimal.ZERO) < 0) {
            this.accruedInterest = BigDecimal.ZERO;
        } else {
            this.accruedInterest = accruedAmount;
        }
    }
    
    /**
     * 평가손익 계산 (실현손익 제외)
     * @return 평가손익 (KRW)
     */
    public BigDecimal getUnrealizedPnL() {
        if (quantity == 0) {
            return BigDecimal.ZERO;
        }
        return currentValue.subtract(totalPurchaseAmount);
    }
    
    /**
     * 수익률 계산 (%)
     * @return 수익률 (소수점)
     */
    public BigDecimal getReturnRate() {
        if (quantity == 0 || totalPurchaseAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        return getUnrealizedPnL()
            .divide(totalPurchaseAmount, 6, RoundingMode.HALF_UP);
    }
    
    /**
     * 총 평가금액 (평가액 + 미수이자)
     * @return 총 평가금액
     */
    public BigDecimal getTotalValue() {
        return currentValue.add(accruedInterest);
    }
    
    /**
     * 포지션 보유 여부
     * @return true if 보유수량 > 0
     */
    public boolean hasPosition() {
        return quantity > 0;
    }
    
    /**
     * 포트폴리오 차단
     */
    public void block() {
        this.status = PortfolioStatus.BLOCKED;
    }
    
    /**
     * 포트폴리오 해지
     */
    public void close() {
        if (hasPosition()) {
            throw new IllegalStateException("보유 포지션이 있는 포트폴리오는 해지할 수 없습니다.");
        }
        this.status = PortfolioStatus.CLOSED;
    }
    
    // =================================
    // 열거형 정의
    // =================================
    
    public enum PortfolioStatus {
        ACTIVE("정상"),
        BLOCKED("거래제한"),
        CLOSED("해지");
        
        @Getter
        private final String description;
        
        PortfolioStatus(String description) {
            this.description = description;
        }
    }
}
