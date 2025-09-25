package com.bank.bondbackoffice.application.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * 매도 주문 요청 DTO
 * 채권 매도 거래 실행 시 사용되는 데이터 전송 객체
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellOrderDto {
    
    @NotNull(message = "포트폴리오 ID는 필수입니다")
    private Long portfolioId;
    
    @NotNull(message = "매도 수량은 필수입니다")
    @Min(value = 1, message = "최소 매도 수량은 1구좌입니다")
    @Max(value = 1000000, message = "최대 매도 수량은 1,000,000구좌입니다")
    private Integer quantity;
    
    @NotNull(message = "매도 단가는 필수입니다")
    @DecimalMin(value = "100.00", message = "최소 매도 단가는 100원입니다")
    @DecimalMax(value = "1000000.00", message = "최대 매도 단가는 1,000,000원입니다")
    @Digits(integer = 7, fraction = 2, message = "매도 단가는 소수점 2자리까지 입력 가능합니다")
    private BigDecimal unitPrice;
    
    @NotBlank(message = "거래 플랫폼은 필수입니다")
    @Pattern(regexp = "^(KRX|K_BOND|OTC)$", message = "유효하지 않은 거래 플랫폼입니다")
    private String tradingPlatform;
    
    @Size(max = 100, message = "거래상대방은 100자 이하여야 합니다")
    private String counterparty;
    
    @Size(max = 200, message = "매도 사유는 200자 이하여야 합니다")
    private String sellReason;
    
    @Size(max = 200, message = "거래 메모는 200자 이하여야 합니다")
    private String memo;
    
    /**
     * 예상 거래금액 계산
     */
    public BigDecimal getExpectedAmount() {
        if (quantity == null || unitPrice == null) {
            return BigDecimal.ZERO;
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
    
    /**
     * 대액거래 여부 (10억원 이상)
     */
    public boolean isLargeTransaction() {
        return getExpectedAmount().compareTo(new BigDecimal("1000000000")) >= 0;
    }
}
