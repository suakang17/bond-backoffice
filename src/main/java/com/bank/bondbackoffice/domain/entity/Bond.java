package com.bank.bondbackoffice.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 채권(債券) 엔티티
 * 카카오뱅크 채권 백오피스 시스템에서 관리하는 채권의 기본 정보를 담는 도메인 엔티티
 * 
 * 주요 기능:
 * - 채권 발행 정보 관리 (발행자, 만기일, 쿠폰율 등)
 * - 이자 계산 로직 (단리/복리 지원)
 * - KOFIA 기준 채권 분류 관리
 * 
 * 업무 가정:
 * - 쿠폰 지급은 연 1회 (단순화)
 * - 액면가는 KRW 10,000 고정 (표준화)
 * - 신용등급은 AAA~D 등급 (한국신용평가 기준)
 */
@Entity
@Table(name = "bonds", indexes = {
    @Index(name = "idx_bond_issuer", columnList = "issuer"),
    @Index(name = "idx_bond_maturity", columnList = "maturity_date"),
    @Index(name = "idx_bond_isin", columnList = "isin_code", unique = true)
})
@EntityListeners(AuditingEntityListener.class)
@Getter  // 읽기만 허용
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA용 기본 생성자
@AllArgsConstructor(access = AccessLevel.PRIVATE)   // Builder용 생성자
@Builder
@ToString(exclude = {"portfolios"})  // 순환참조 방지
public class Bond {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bond_id")
    private Long id;
    
    /**
     * ISIN 코드 (International Securities Identification Number)
     * 한국: KR로 시작하는 12자리 코드 (예: KR1234567890)
     */
    @Column(name = "isin_code", unique = true, nullable = false, length = 12)
    private String isinCode;
    
    /**
     * 채권 발행자
     * 예: "대한민국정부", "한국전력공사", "삼성전자"
     */
    @Column(name = "issuer", nullable = false, length = 100)
    private String issuer;
    
    /**
     * 채권명
     * 예: "국고채권 5년 2024-12"
     */
    @Column(name = "bond_name", nullable = false, length = 200)
    private String bondName;
    
    /**
     * 발행일자
     */
    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;
    
    /**
     * 만기일자
     */
    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;
    
    /**
     * 쿠폰율 (연 단위, 소수점 4자리)
     * 예: 0.0300 = 3.00%
     */
    @Column(name = "coupon_rate", nullable = false, precision = 8, scale = 4)
    private BigDecimal couponRate;
    
    /**
     * 액면가 (KRW 단위)
     * 한국 채권 시장 표준: 10,000원
     */
    @Column(name = "face_value", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal faceValue = new BigDecimal("10000.00");
    
    /**
     * 채권 종류
     * GOVERNMENT: 국채, CORPORATE: 회사채, MUNICIPAL: 지방채, FINANCIAL: 금융채
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "bond_type", nullable = false, length = 20)
    private BondType bondType;
    
    /**
     * 신용등급
     * 한국신용평가(KR), 나이스신용평가(NICE), 한국기업평가(KIS) 기준
     */
    @Column(name = "credit_rating", length = 10)
    private String creditRating;
    
    /**
     * 상장여부
     * true: 상장 (KRX 거래 가능), false: 비상장 (OTC만 거래)
     */
    @Column(name = "is_listed", nullable = false)
    @Builder.Default
    private Boolean isListed = false;
    
    /**
     * 채권 상태
     * ACTIVE: 활성, MATURED: 만기, DEFAULTED: 부도, SUSPENDED: 거래정지
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private BondStatus status = BondStatus.ACTIVE;
    
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // =================================
    // 도메인 비즈니스 로직 (Domain Methods)
    // 순수한 비즈니스 규칙과 계산만 담당
    // =================================
    
    /**
     * 연간 이자 계산
     * @param principalAmount 원금
     * @return 연간 이자액 (KRW)
     */
    public BigDecimal calculateAnnualInterest(BigDecimal principalAmount) {
        validatePrincipalAmount(principalAmount);
        
        return principalAmount
            .multiply(couponRate)
            .setScale(2, RoundingMode.HALF_UP);
    }
    
    /**
     * 일할계산 이자 계산 (실제 일수 기준)
     * @param principalAmount 원금
     * @param days 보유일수
     * @return 일할계산 이자액
     */
    public BigDecimal calculateDailyInterest(BigDecimal principalAmount, int days) {
        validatePrincipalAmount(principalAmount);
        
        if (days <= 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal annualInterest = calculateAnnualInterest(principalAmount);
        return annualInterest
            .multiply(BigDecimal.valueOf(days))
            .divide(BigDecimal.valueOf(365), 2, RoundingMode.HALF_UP);
    }
    
    /**
     * 만기 여부 확인
     * @return true if 만기도래
     */
    public boolean isMatured() {
        return LocalDate.now().isAfter(maturityDate) || LocalDate.now().isEqual(maturityDate);
    }
    
    /**
     * 만기까지 남은 일수
     * @return 남은 일수 (음수면 만기 경과)
     */
    public long getDaysToMaturity() {
        return LocalDate.now().until(maturityDate).getDays();
    }
    
    /**
     * 정부채 여부 확인 (무위험 자산)
     * @return true if 국채
     */
    public boolean isGovernmentBond() {
        return BondType.GOVERNMENT.equals(this.bondType);
    }
    
    /**
     * 투자등급 여부 확인 (BBB- 이상)
     * @return true if 투자등급
     */
    public boolean isInvestmentGrade() {
        if (creditRating == null) {
            return false;
        }
        
        // 한국 신용평가 기준 투자등급: AAA, AA+, AA, AA-, A+, A, A-, BBB+, BBB, BBB-
        String[] investmentGrades = {"AAA", "AA+", "AA", "AA-", "A+", "A", "A-", "BBB+", "BBB", "BBB-"};
        for (String grade : investmentGrades) {
            if (grade.equals(creditRating)) {
                return true;
            }
        }
        return false;
    }
    
    // =================================
    // 상태 변경 메서드 (Domain Commands)
    // 비즈니스 규칙을 포함한 상태 변경
    // =================================
    
    /**
     * 채권 활성화
     * 비즈니스 규칙: 만료된 채권은 활성화할 수 없음
     */
    public void activate() {
        if (isMatured()) {
            throw new IllegalStateException("만료된 채권은 활성화할 수 없습니다");
        }
        this.status = BondStatus.ACTIVE;
    }
    
    /**
     * 채권 만기 처리
     * 비즈니스 규칙: 만기일이 되어야 만기 처리 가능
     */
    public void mature() {
        if (!isMatured()) {
            throw new IllegalStateException("만기일이 되지 않은 채권은 만기 처리할 수 없습니다");
        }
        this.status = BondStatus.MATURED;
    }
    
    /**
     * 채권 거래 정지
     */
    public void suspend() {
        if (this.status == BondStatus.MATURED) {
            throw new IllegalStateException("만료된 채권은 거래정지할 수 없습니다");
        }
        this.status = BondStatus.SUSPENDED;
    }
    
    /**
     * 신용등급 변경 (도메인 서비스에서 호출)
     */
    public void changeCreditRating(String newRating) {
        if (isMatured()) {
            throw new IllegalStateException("만료된 채권의 신용등급은 변경할 수 없습니다");
        }
        this.creditRating = newRating;
    }
    
    // =================================
    // Private Helper Methods
    // =================================
    
    private void validatePrincipalAmount(BigDecimal principalAmount) {
        if (principalAmount == null || principalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("원금은 0보다 커야 합니다");
        }
    }
    
    // =================================
    // 열거형 정의
    // =================================
    
    public enum BondType {
        GOVERNMENT("국채"),
        CORPORATE("회사채"), 
        MUNICIPAL("지방채"),
        FINANCIAL("금융채");
        
        @Getter
        private final String description;
        
        BondType(String description) {
            this.description = description;
        }
    }
    
    public enum BondStatus {
        ACTIVE("활성"),
        MATURED("만기"),
        DEFAULTED("부도"),
        SUSPENDED("거래정지");
        
        @Getter
        private final String description;
        
        BondStatus(String description) {
            this.description = description;
        }
    }
}
