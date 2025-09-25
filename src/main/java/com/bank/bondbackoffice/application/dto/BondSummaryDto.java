package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 채권 요약 DTO
 * 다른 DTO에서 채권 정보를 간략히 표시할 때 사용
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BondSummaryDto {
    
    private Long id;
    private String isinCode;
    private String issuer;
    private String bondName;
    private LocalDate maturityDate;
    private BigDecimal couponRate;
    private String bondType;
    private String bondTypeDescription;
    private String creditRating;
    private Boolean isListed;
    private String status;
    
    /**
     * 쿠폰율 퍼센트 표시
     */
    public String getCouponRatePercent() {
        if (couponRate == null) {
            return "0.00%";
        }
        return couponRate.multiply(BigDecimal.valueOf(100))
                .setScale(2, java.math.RoundingMode.HALF_UP) + "%";
    }
    
    /**
     * 채권 표시명 (발행자 + 채권명)
     */
    public String getDisplayName() {
        return String.format("%s %s", issuer, bondName);
    }
}
