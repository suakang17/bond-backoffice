package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 채권 응답 DTO
 * 채권 정보 조회 시 반환되는 데이터 전송 객체
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BondResponseDto {
    
    private Long id;
    private String isinCode;
    private String issuer;
    private String bondName;
    private LocalDate issueDate;
    private LocalDate maturityDate;
    private BigDecimal couponRate;
    private String couponRatePercent;
    private BigDecimal faceValue;
    private String bondType;
    private String bondTypeDescription;
    private String creditRating;
    private Boolean isListed;
    private String status;
    private String statusDescription;
    private Long daysToMaturity;
    private Boolean isMatured;
    private Boolean isGovernmentBond;
    private Boolean isInvestmentGrade;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String remarks;
    
    /**
     * 쿠폰율을 퍼센트 문자열로 변환
     */
    public String getCouponRatePercent() {
        if (couponRate == null) {
            return "0.00%";
        }
        return couponRate.multiply(BigDecimal.valueOf(100))
                .setScale(2, java.math.RoundingMode.HALF_UP) + "%";
    }
    
    /**
     * 표준 이자 계산 (액면가 기준)
     */
    public BigDecimal getAnnualInterestAmount() {
        if (couponRate == null || faceValue == null) {
            return BigDecimal.ZERO;
        }
        
        return faceValue.multiply(couponRate)
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
