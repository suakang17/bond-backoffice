package com.bank.bondbackoffice.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 채권 응답 DTO (불변 Record)
 * Controller에서 외부로 응답하는 순수한 데이터 전달 객체
 */
public record BondResponseDto(
        Long id,
        String isinCode,
        String issuer,
        String bondName,
        LocalDate issueDate,
        LocalDate maturityDate,
        BigDecimal couponRate,
        BigDecimal faceValue,
        String bondType,
        String bondTypeDescription,
        String creditRating,
        Boolean isListed,
        String status,
        String statusDescription,
        Long daysToMaturity,
        Boolean isMatured,
        Boolean isInvestmentGrade,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
