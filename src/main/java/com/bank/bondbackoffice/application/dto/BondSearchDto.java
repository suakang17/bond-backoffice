package com.bank.bondbackoffice.application.dto;

import com.bank.bondbackoffice.infrastructure.config.validation.ValidLocalDateRange;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 채권 검색 조건 DTO (불변 Record)
 * Controller에서 검색 요청을 받는 순수한 데이터 전달 객체
 */
@ValidLocalDateRange(
    startDateField = "issueDateFrom",
    endDateField = "issueDateTo",
    message = "발행일 종료일은 시작일보다 늦어야 합니다"
)
@ValidLocalDateRange(
    startDateField = "maturityDateFrom", 
    endDateField = "maturityDateTo",
    message = "만기일 종료일은 시작일보다 늦어야 합니다"
)
public record BondSearchDto(
        String issuer,                    // 발행자 (부분 검색)
        String bondName,                  // 채권명 (부분 검색)
        String bondType,                  // 채권 종류
        String creditRating,              // 신용등급
        Boolean isListed,                 // 상장여부
        LocalDate issueDateFrom,          // 발행일 시작
        LocalDate issueDateTo,            // 발행일 종료
        LocalDate maturityDateFrom,       // 만기일 시작
        LocalDate maturityDateTo,         // 만기일 종료
        BigDecimal minCouponRate,         // 최소 쿠폰율
        BigDecimal maxCouponRate,         // 최대 쿠폰율
        Boolean investmentGradeOnly       // 투자등급만 조회
) {
}
