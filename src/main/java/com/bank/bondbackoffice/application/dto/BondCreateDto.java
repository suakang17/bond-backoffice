package com.bank.bondbackoffice.application.dto;

import com.bank.bondbackoffice.infrastructure.config.validation.ValidCouponRate;
import com.bank.bondbackoffice.infrastructure.config.validation.ValidLocalDateRange;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 채권 생성 요청 DTO (불변 Record)
 * Controller에서 외부 요청을 받는 순수한 데이터 전달 객체
 */
@ValidLocalDateRange(
    startDateField = "issueDate",
    endDateField = "maturityDate", 
    message = "만기일은 발행일보다 늦어야 합니다"
)
@ValidCouponRate(
    couponRateField = "couponRate",
    bondTypeField = "bondType"
)
public record BondCreateDto(
        
        @NotBlank(message = "ISIN 코드는 필수입니다")
        @Pattern(regexp = "^KR\\d{10}$", message = "ISIN 코드는 KR로 시작하는 12자리여야 합니다")
        String isinCode,
        
        @NotBlank(message = "발행자는 필수입니다")
        @Size(max = 100, message = "발행자는 100자 이하여야 합니다")
        String issuer,
        
        @NotBlank(message = "채권명은 필수입니다")
        @Size(max = 200, message = "채권명은 200자 이하여야 합니다")
        String bondName,
        
        @NotNull(message = "발행일은 필수입니다")
        LocalDate issueDate,
        
        @NotNull(message = "만기일은 필수입니다")
        LocalDate maturityDate,
        
        @NotNull(message = "쿠폰율은 필수입니다")
        @DecimalMin(value = "0.0000", message = "쿠폰율은 0 이상이어야 합니다")
        @DecimalMax(value = "1.0000", message = "쿠폰율은 1 이하여야 합니다")
        @Digits(integer = 1, fraction = 4, message = "쿠폰율은 소수점 4자리까지 가능합니다")
        BigDecimal couponRate,
        
        @NotNull(message = "채권 종류는 필수입니다")
        String bondType,
        
        @Size(max = 10, message = "신용등급은 10자 이하여야 합니다")
        String creditRating,
        
        Boolean isListed  // null 허용 (기본값 false 처리는 Application Layer에서)
) {
}
