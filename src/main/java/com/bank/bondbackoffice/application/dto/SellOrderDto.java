package com.bank.bondbackoffice.application.dto;

import com.bank.bondbackoffice.infrastructure.config.validation.ValidTradingAmount;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * 매도 주문 요청 DTO (불변 Record)
 * Controller에서 외부 요청을 받는 순수한 데이터 전달 객체
 */
@ValidTradingAmount(
    quantityField = "quantity",
    unitPriceField = "unitPrice",
    minAmount = 100_000L,  // 매도는 최소 금액 더 낮게
    maxAmount = 10_000_000_000L
)
public record SellOrderDto(
        
        @NotNull(message = "포트폴리오 ID는 필수입니다")
        @Positive(message = "포트폴리오 ID는 양수여야 합니다")
        Long portfolioId,
        
        @NotNull(message = "주문 수량은 필수입니다")
        @Min(value = 1, message = "주문 수량은 1 이상이어야 합니다")
        Integer quantity,
        
        @NotNull(message = "단가는 필수입니다")
        @DecimalMin(value = "0.01", message = "단가는 0.01 이상이어야 합니다")
        @Digits(integer = 10, fraction = 2, message = "단가는 소수점 2자리까지 가능합니다")
        BigDecimal unitPrice,
        
        @NotBlank(message = "거래 플랫폼은 필수입니다")
        String tradingPlatform,
        
        @Size(max = 100, message = "거래상대방은 100자 이하여야 합니다")
        String counterparty
) {
}
