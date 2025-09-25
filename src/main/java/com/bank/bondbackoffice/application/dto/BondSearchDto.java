package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 채권 검색 조건 DTO
 * 채권 검색 시 사용되는 필터 조건들
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BondSearchDto {
    
    private String isinCode;
    private String issuer;
    private String bondName;
    private String bondType;
    private String creditRating;
    private LocalDate issueDateFrom;
    private LocalDate issueDateTo;
    private LocalDate maturityDateFrom;
    private LocalDate maturityDateTo;
    private BigDecimal couponRateMin;
    private BigDecimal couponRateMax;
    private Boolean isListed;
    private String status;
    private Boolean investmentGradeOnly;
    private Boolean nearMaturityOnly;
    private Integer nearMaturityDays;
}
